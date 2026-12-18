package com.lans.scm.hycsync.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lans.scm.hycsync.boundary.HycPayloadParser;
import com.lans.scm.hycsync.config.HycSyncAutoConfig;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.model.*;
import com.lans.scm.hycsync.port.HycClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

@Component
public class RealHttpHycClient implements HycClient {
    public static final String PATH_AUTH_TOKEN = "/hyc/open/v2/auth/token";
    public static final String PATH_GOODS_QUERY = "/hyc/open/v2/goods/query";
    public static final String PATH_SUPPLIERS_QUERY = "/hyc/open/v2/suppliers/query";
    public static final String PATH_WAREHOUSES_QUERY = "/hyc/open/v2/warehouses/query";
    public static final String PATH_CUSTOMERS_QUERY = "/hyc/open/v2/customers/query";
    public static final String PATH_SALE_ORDERS_QUERY = "/hyc/open/v2/sale-orders/query";
    public static final String PATH_SALE_OUTBOUNDS_CREATE = "/hyc/open/v2/sale-outbounds/create";

    private static final String HEADER_APP_KEY = "X-Hyc-AppKey";
    private static final String HEADER_BOOK_ID = "X-Hyc-BookId";

    private final RestClient defaultRestClient;
    private final HycPayloadParser parser;
    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<Integer, RestClient> timeoutClients = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CachedToken> tokenCache = new ConcurrentHashMap<>();

    public RealHttpHycClient(
            @Qualifier("hycRestClient") RestClient defaultRestClient,
            HycPayloadParser parser,
            ObjectMapper objectMapper
    ) {
        this.defaultRestClient = defaultRestClient;
        this.parser = parser;
        this.objectMapper = objectMapper;
    }

    @Override
    public HycAdapterMode adapterMode() {
        return HycAdapterMode.REAL;
    }

    @Override
    public HycConnectionTestResult testConnection(HycConnectionSpec spec) {
        long start = System.currentTimeMillis();
        try {
            HycToken token = fetchFreshToken(spec);
            cacheToken(spec, token);
            long latency = System.currentTimeMillis() - start;
            return new HycConnectionTestResult(true, latency, "HYC connection verified", HycAdapterMode.REAL);
        } catch (HycBoundaryException ex) {
            long latency = System.currentTimeMillis() - start;
            return new HycConnectionTestResult(false, latency, "HYC connection rejected (" + ex.getCode() + ")", HycAdapterMode.REAL);
        } catch (RuntimeException ex) {
            long latency = System.currentTimeMillis() - start;
            return new HycConnectionTestResult(false, latency, "HYC connection failed", HycAdapterMode.REAL);
        }
    }

    @Override
    public HycPage<HycGoodsRecord> fetchGoods(HycConnectionSpec spec, HycPageRequest request) {
        return postPage(spec, PATH_GOODS_QUERY, request, parser::parseGoodsPage);
    }

    @Override
    public HycPage<HycSupplierRecord> fetchSuppliers(HycConnectionSpec spec, HycPageRequest request) {
        return postPage(spec, PATH_SUPPLIERS_QUERY, request, parser::parseSuppliersPage);
    }

    @Override
    public HycPage<HycWarehouseRecord> fetchWarehouses(HycConnectionSpec spec, HycPageRequest request) {
        return postPage(spec, PATH_WAREHOUSES_QUERY, request, parser::parseWarehousesPage);
    }

    @Override
    public HycPage<HycCustomerRecord> fetchCustomers(HycConnectionSpec spec, HycPageRequest request) {
        return postPage(spec, PATH_CUSTOMERS_QUERY, request, parser::parseCustomersPage);
    }

    @Override
    public HycPage<HycSaleOrderRecord> fetchSaleOrders(HycConnectionSpec spec, HycPageRequest request) {
        return postPage(spec, PATH_SALE_ORDERS_QUERY, request, parser::parseSaleOrdersPage);
    }

    @Override
    public HycSaleOutboundAck pushSaleOutbound(HycConnectionSpec spec, HycSaleOutboundPushRequest request) {
        String bodyJson = toJson(request);
        String responseBody = executeAuthorizedPost(spec, PATH_SALE_OUTBOUNDS_CREATE, bodyJson);
        return parser.parseSaleOutboundAck(responseBody);
    }

    public void clearTokenCache() {
        tokenCache.clear();
    }

    private <T> HycPage<T> postPage(
            HycConnectionSpec spec,
            String path,
            HycPageRequest request,
            Function<String, HycPage<T>> responseParser
    ) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("bookId", spec.bookId());
        payload.put("pageIndex", request.pageIndex());
        payload.put("pageSize", request.pageSize());
        if (request.modifiedSince() != null && !request.modifiedSince().isBlank()) {
            payload.put("modifiedSince", request.modifiedSince());
        }
        String responseBody = executeAuthorizedPost(spec, path, toJson(payload));
        return responseParser.apply(responseBody);
    }

    private String executeAuthorizedPost(HycConnectionSpec spec, String path, String requestBodyJson) {
        String token = getOrAcquireToken(spec);
        HttpCallResult result = executeWithRetry(spec, path, requestBodyJson, token);
        if (result.statusCode() == 401) {
            tokenCache.remove(credentialKey(spec));
            HycToken refreshed = fetchFreshToken(spec);
            cacheToken(spec, refreshed);
            result = executeWithRetry(spec, path, requestBodyJson, refreshed.openToken());
        }
        if (result.statusCode() < 200 || result.statusCode() >= 300) {
            throw new HycBoundaryException(
                    "HTTP_" + result.statusCode(),
                    path + ": HYC returned HTTP " + result.statusCode()
            );
        }
        return result.body();
    }

    private String getOrAcquireToken(HycConnectionSpec spec) {
        String key = credentialKey(spec);
        CachedToken cached = tokenCache.get(key);
        long now = Instant.now().toEpochMilli();
        if (cached != null && now < cached.expiresAtEpochMs()) {
            return cached.openToken();
        }
        HycToken fresh = fetchFreshToken(spec);
        cacheToken(spec, fresh);
        return fresh.openToken();
    }

    private HycToken fetchFreshToken(HycConnectionSpec spec) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("appKey", spec.appKey());
        body.put("appSecret", spec.appSecret());
        body.put("bookId", spec.bookId());
        HttpCallResult result = executeWithRetry(spec, PATH_AUTH_TOKEN, toJson(body), null);
        if (result.statusCode() < 200 || result.statusCode() >= 300) {
            throw new HycBoundaryException(
                    "AUTH_HTTP_" + result.statusCode(),
                    PATH_AUTH_TOKEN + ": HYC auth returned HTTP " + result.statusCode()
            );
        }
        return parser.parseToken(result.body());
    }

    private void cacheToken(HycConnectionSpec spec, HycToken token) {
        long safetyWindowSec = token.expiresIn() > 120 ? 60L : Math.max(1L, token.expiresIn() / 2L);
        long expiresAt = Instant.now().toEpochMilli() + Math.max(1L, token.expiresIn() - safetyWindowSec) * 1000L;
        tokenCache.put(credentialKey(spec), new CachedToken(token.openToken(), expiresAt));
    }

    private HttpCallResult executeWithRetry(
            HycConnectionSpec spec,
            String path,
            String requestBodyJson,
            String bearerToken
    ) {
        int maxRetries = Math.max(0, spec.maxRetries());
        String fullUrl = normalizeBaseUrl(spec.baseUrl()) + path;
        RestClient client = clientForTimeout(spec.timeoutMs());
        RuntimeException lastIoException = null;

        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                RestClient.RequestBodySpec reqSpec = client.post()
                        .uri(fullUrl)
                        .contentType(MediaType.APPLICATION_JSON);
                if (bearerToken != null) {
                    reqSpec = reqSpec
                            .header("Authorization", "Bearer " + bearerToken)
                            .header(HEADER_APP_KEY, spec.appKey())
                            .header(HEADER_BOOK_ID, spec.bookId());
                }
                HttpCallResult result = reqSpec.body(requestBodyJson).exchange((req, res) -> {
                    int status = res.getStatusCode().value();
                    byte[] bytes = res.getBody().readAllBytes();
                    String body = new String(bytes, StandardCharsets.UTF_8);
                    return new HttpCallResult(status, body);
                });
                if (result.statusCode() >= 500 && attempt < maxRetries) {
                    sleepBackoff(attempt);
                    continue;
                }
                return result;
            } catch (ResourceAccessException ex) {
                lastIoException = ex;
                if (attempt < maxRetries) {
                    sleepBackoff(attempt);
                    continue;
                }
                throw new HycSyncException("HYC_IO_ERROR", path + ": failed after " + (attempt + 1) + " attempts", ex);
            } catch (RuntimeException ex) {
                if (ex.getCause() instanceof IOException && attempt < maxRetries) {
                    lastIoException = ex;
                    sleepBackoff(attempt);
                    continue;
                }
                throw ex;
            }
        }
        throw new HycSyncException("HYC_IO_ERROR", path + ": exhausted retries", lastIoException);
    }

    private RestClient clientForTimeout(int timeoutMs) {
        if (timeoutMs <= 0 || timeoutMs == HycSyncAutoConfig.DEFAULT_HTTP_TIMEOUT_MS) {
            return defaultRestClient;
        }
        return timeoutClients.computeIfAbsent(timeoutMs, t -> HycSyncAutoConfig.createRestClient(t, t));
    }

    private void sleepBackoff(int attempt) {
        long delayMs = Math.min(500L, 50L * (attempt + 1));
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private String normalizeBaseUrl(String baseUrl) {
        String trimmed = baseUrl.trim();
        return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }

    private String credentialKey(HycConnectionSpec spec) {
        return normalizeBaseUrl(spec.baseUrl()) + "|" + spec.bookId() + "|" + spec.appKey() + "|" + sha256(spec.appSecret());
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new HycSyncException("JSON_SERIALIZATION_ERROR", "Failed to serialize HYC request", ex);
        }
    }

    private record CachedToken(String openToken, long expiresAtEpochMs) {
    }

    private record HttpCallResult(int statusCode, String body) {
    }
}
