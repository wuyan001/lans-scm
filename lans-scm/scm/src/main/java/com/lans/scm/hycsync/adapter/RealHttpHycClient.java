package com.lans.scm.hycsync.adapter;

import com.lans.scm.hycsync.auth.HycAuthErrors;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lans.scm.hycsync.auth.ChanjetTokenProvider;
import com.lans.scm.hycsync.boundary.ChanjetWireParser;
import com.lans.scm.hycsync.boundary.HycPayloadParser;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.exception.HycOutboundUncertainException;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.model.*;
import com.lans.scm.hycsync.port.HycClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Chanjet OpenAPI adapter (enterprise self-built app). Every business call carries
 * {@code appKey}, {@code appSecret}, {@code openToken} and JSON content type.
 * <p>
 * Read calls may retry transient transport failures (bounded by {@code maxRetries}) and may
 * re-acquire the token once when the platform says it is void. The outbound write is different:
 * exactly one HTTP attempt, and an unknown outcome surfaces as {@link HycOutboundUncertainException}
 * so the caller moves the bill to VERIFY_REQUIRED instead of re-sending.
 */
@Slf4j
@Component
public class RealHttpHycClient implements HycClient {
    public static final String ACCOUNTING_PREFIX = "/accounting/openapi/cc";
    public static final String PATH_BOOKS = ACCOUNTING_PREFIX + "/book/findByEnterpriseId";
    public static final String PATH_PRODUCT_LIST = ACCOUNTING_PREFIX + "/product/list/";
    public static final String PATH_PARTY_QUERY = ACCOUNTING_PREFIX + "/party/custvendor/query/";
    public static final String PATH_WAREHOUSE_LIST = ACCOUNTING_PREFIX + "/warehouse/list/";
    public static final String PATH_SALES_ORDER_LIST = ACCOUNTING_PREFIX + "/salesorder/list/";
    public static final String PATH_SALES_ORDER_QUERY = ACCOUNTING_PREFIX + "/salesorder/query/";
    public static final String PATH_STOCKOUT_ADD = ACCOUNTING_PREFIX + "/salesstockout/add/";
    public static final String PATH_STOCKOUT_LIST = ACCOUNTING_PREFIX + "/salesstockout/list/";
    public static final String BOOK_QUERY_TYPE = "BINDING_TO_THIRD_PLATFORM";

    private static final String STAGE_CONFIG = "CONFIG";
    private static final String STAGE_TOKEN = "TOKEN";
    private static final String STAGE_BOOK = "BOOK";
    private static final String STAGE_PROBE = "PROBE";
    private static final int STOCKOUT_LIST_PAGE_SIZE = 50;

    private final HycHttp http;
    private final HycPayloadParser parser;
    private final ChanjetWireParser wire;
    private final ChanjetTokenProvider tokenProvider;
    private final ObjectMapper objectMapper;

    public RealHttpHycClient(HycHttp http, HycPayloadParser parser, ChanjetWireParser wire,
                             ChanjetTokenProvider tokenProvider, ObjectMapper objectMapper) {
        this.http = http;
        this.parser = parser;
        this.wire = wire;
        this.tokenProvider = tokenProvider;
        this.objectMapper = objectMapper;
    }

    @Override
    public HycAdapterMode adapterMode() {
        return HycAdapterMode.REAL;
    }

    // ------------------------------------------------------------------ four-stage test

    @Override
    public HycConnectionTestResult testConnection(HycConnectionSpec spec) {
        long start = System.currentTimeMillis();
        HycTokenMode mode;
        try {
            tokenProvider.requireConfigured(spec);
            mode = tokenProvider.resolveMode(spec);
        } catch (HycBoundaryException ex) {
            return fail(start, spec, STAGE_CONFIG, ex.getCode(), ex.getMessage());
        }

        String token;
        try {
            token = tokenProvider.requireToken(spec);
        } catch (HycBoundaryException ex) {
            return fail(start, spec, STAGE_TOKEN, ex.getCode(), ex.getMessage());
        } catch (HycSyncException ex) {
            return fail(start, spec, STAGE_TOKEN, ex.getCode(), ex.getMessage());
        }

        boolean bookVerified = false;
        String bookHint = null;
        try {
            List<String> bookIds = fetchBookIds(spec, token);
            bookVerified = bookIds.contains(spec.bookId());
            if (!bookVerified) {
                bookHint = HycAuthErrors.hintFor("BOOK_NOT_FOUND");
            }
        } catch (RuntimeException ex) {
            // Auxiliary diagnosis only: a missing permission here never fails the test.
            bookHint = "账套列表诊断未通过 (" + codeOf(ex) + ")，不影响主探针结论";
        }

        try {
            HycPage<HycGoodsRecord> probe = postPage(spec, token, PATH_PRODUCT_LIST + spec.bookId(),
                    productBody(HycPageRequest.of(1, 1, null)), 1, 1, parser::parseGoodsPage, true);
            String message = "鉴权通过，目标账套商品查询通过（模式 " + mode + "，探针返回 " + probe.list().size() + " 条）";
            if (!bookVerified) {
                message += bookHint != null ? "；" + bookHint : "；账套列表未包含目标账套（仅作诊断）";
            }
            long latency = System.currentTimeMillis() - start;
            return new HycConnectionTestResult(true, latency, message, HycAdapterMode.REAL, mode, STAGE_PROBE,
                    null, bookVerified ? null : bookHint, bookVerified);
        } catch (RuntimeException ex) {
            String code = codeOf(ex);
            String hint = HycAuthErrors.hintFor(code);
            if (hint == null || ex instanceof HycSyncException) {
                hint = HycAuthErrors.hintFor("BUSINESS_PROBE_FAILED");
            }
            String detail = ex instanceof HycBoundaryException || ex instanceof HycSyncException
                    ? ex.getMessage() : "目标账套业务探针失败";
            if (bookHint != null) {
                detail += "；" + bookHint;
            }
            return new HycConnectionTestResult(false, System.currentTimeMillis() - start,
                    detail, HycAdapterMode.REAL, mode, STAGE_PROBE, code, hint, bookVerified);
        }
    }

    private HycConnectionTestResult fail(long start, HycConnectionSpec spec, String stage, String code, String message) {
        return fail(start, spec, stage, code, message, HycAuthErrors.hintFor(code));
    }

    private HycConnectionTestResult fail(long start, HycConnectionSpec spec, String stage, String code,
                                         String message, String hint) {
        long latency = System.currentTimeMillis() - start;
        return new HycConnectionTestResult(false, latency, message, HycAdapterMode.REAL,
                spec.tokenMode() == null ? HycTokenMode.AUTO : spec.tokenMode(), stage, code, hint, null);
    }

    private static String codeOf(RuntimeException ex) {
        if (ex instanceof HycBoundaryException b) {
            return b.getCode();
        }
        if (ex instanceof HycSyncException s) {
            return s.getCode();
        }
        return ex.getClass().getSimpleName();
    }

    // ------------------------------------------------------------------ archives

    @Override
    public HycPage<HycGoodsRecord> fetchGoods(HycConnectionSpec spec, HycPageRequest request) {
        return postPage(spec, PATH_PRODUCT_LIST + spec.bookId(), productBody(request), request.pageIndex(),
                Math.min(20, request.pageSize()), parser::parseGoodsPage);
    }

    @Override
    public HycPage<HycSupplierRecord> fetchSuppliers(HycConnectionSpec spec, HycPageRequest request) {
        return postPage(spec, PATH_PARTY_QUERY + spec.bookId(), partyBody(request, HycPayloadParser.SUPPLIER_ROLES),
                request.pageIndex(), request.pageSize(), parser::parseSuppliersPage);
    }

    @Override
    public HycPage<HycCustomerRecord> fetchCustomers(HycConnectionSpec spec, HycPageRequest request) {
        return postPage(spec, PATH_PARTY_QUERY + spec.bookId(), partyBody(request, HycPayloadParser.CUSTOMER_ROLES),
                request.pageIndex(), request.pageSize(), parser::parseCustomersPage);
    }

    @Override
    public HycPage<HycWarehouseRecord> fetchWarehouses(HycConnectionSpec spec, HycPageRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("pageNo", request.pageIndex());
        body.put("pageSize", Math.min(20, request.pageSize()));
        body.put("isQueryShippingWarehouse", true);
        if (request.codeFilter() != null) {
            body.put("code", request.codeFilter());
        }
        return postPage(spec, PATH_WAREHOUSE_LIST + spec.bookId(), body, request.pageIndex(), Math.min(20, request.pageSize()),
                parser::parseWarehousesPage);
    }

    @Override
    public HycPage<HycSaleOrderRecord> fetchSaleOrders(HycConnectionSpec spec, HycPageRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("page", request.pageIndex());
        body.put("pageSize", request.pageSize());
        body.put("redBlueFlagEnum", Map.of("value", "BLUE"));
        if (request.codeFilter() != null) {
            body.put("voucherCode", request.codeFilter());
        }
        return postPage(spec, PATH_SALES_ORDER_LIST + spec.bookId(), body, request.pageIndex(), request.pageSize(),
                parser::parseSaleOrdersPage);
    }

    @Override
    public List<HycSaleOrderDetailRecord> fetchSaleOrderDetail(HycConnectionSpec spec, String orderId) {
        String path = PATH_SALES_ORDER_QUERY + orderId + "/" + spec.bookId();
        HycHttp.HttpReply reply = authorizedGet(spec, path, true);
        return parser.parseSaleOrderDetail(reply.body());
    }

    public List<String> fetchBookIds(HycConnectionSpec spec) {
        return fetchBookIds(spec, tokenProvider.requireToken(spec));
    }

    private List<String> fetchBookIds(HycConnectionSpec spec, String token) {
        HycHttp.HttpReply reply = http.get(base(spec) + PATH_BOOKS + "?queryType=" + BOOK_QUERY_TYPE,
                businessHeaders(spec, token), spec.timeoutMs());
        if (!reply.is2xx()) {
            throw new HycBoundaryException("HTTP_" + reply.status(), "book lookup replied HTTP " + reply.status());
        }
        return parser.parseBookIds(reply.body());
    }

    // ------------------------------------------------------------------ write-back

    /**
     * Exactly one attempt. 408/5xx/transport failure/unreadable reply/success without id →
     * uncertain; other 4xx or a success=false envelope → explicit rejection.
     */
    @Override
    public HycSaleOutboundAck pushSaleOutbound(HycConnectionSpec spec, HycSaleOutboundPushRequest request) {
        String token;
        String bodyJson;
        try {
            token = tokenProvider.requireToken(spec);
            bodyJson = ChanjetSalesStockoutBuilder.toWireJson(objectMapper, request);
        } catch (RuntimeException preflight) {
            throw new com.lans.scm.hycsync.exception.HycOutboundRejectedException(
                    "OUTBOUND_NOT_SENT", "Preflight failed before sending: " + codeOf(preflight));
        }
        String path = PATH_STOCKOUT_ADD + spec.bookId();
        HycHttp.HttpReply reply;
        try {
            reply = http.post(base(spec) + path, businessHeaders(spec, token), bodyJson, spec.timeoutMs());
        } catch (HycSyncException ex) {
            throw new HycOutboundUncertainException("OUTCOME_UNKNOWN", path + ": no reply from Chanjet", ex);
        }
        log.info("Chanjet salesstockout/add for outbound={} replied HTTP {}", request.idempotencyKey(), reply.status());
        if (reply.status() == 408 || reply.status() >= 500 || reply.status() / 100 == 3) {
            throw new HycOutboundUncertainException("OUTCOME_UNKNOWN",
                    path + ": Chanjet replied HTTP " + reply.status());
        }
        if (!reply.is2xx()) {
            throw parser.rejected(reply.body());
        }
        try {
            return parser.parseSaleOutboundAck(reply.body());
        } catch (HycBoundaryException ex) {
            if ("MISSING_BILL_ID".equals(ex.getCode())) {
                throw new HycOutboundUncertainException("OUTCOME_UNKNOWN", ex.getMessage());
            }
            if (ex.getCode() != null && ex.getCode().startsWith("HYC_ERROR_")) {
                throw parser.rejected(reply.body());
            }
            throw new HycOutboundUncertainException("OUTCOME_UNKNOWN",
                    path + ": success reply could not be read (" + ex.getCode() + ")");
        }
    }

    @Override
    public List<HycSaleOutboundRecord> querySaleOutbounds(HycConnectionSpec spec, String voucherCode) {
        List<HycSaleOutboundRecord> found = queryStockouts(spec, "voucherCode", voucherCode);
        if (!found.isEmpty()) {
            return found;
        }
        return queryStockouts(spec, "voucherExternalCode", voucherCode);
    }

    private List<HycSaleOutboundRecord> queryStockouts(HycConnectionSpec spec, String field, String code) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("page", 1);
        body.put("pageSize", STOCKOUT_LIST_PAGE_SIZE);
        body.put(field, List.of(code));
        String path = PATH_STOCKOUT_LIST + spec.bookId();
        String token = tokenProvider.requireToken(spec);
        HycHttp.HttpReply reply = http.post(base(spec) + path, businessHeaders(spec, token), toJson(body), spec.timeoutMs());
        if (!reply.is2xx()) {
            throw new HycBoundaryException("HTTP_" + reply.status(), path + ": Chanjet replied HTTP " + reply.status());
        }
        HycPage<HycSaleOutboundRecord> page = parser.parseSaleOutboundsPage(reply.body(), 1, STOCKOUT_LIST_PAGE_SIZE);
        if (page.hasMore()) throw new HycBoundaryException("VERIFY_INCOMPLETE", "Multiple result pages require manual review");
        return page.list();
    }

    // ------------------------------------------------------------------ shared transport

    private Map<String, Object> productBody(HycPageRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("pageNo", request.pageIndex());
        body.put("pageSize", Math.min(20, request.pageSize()));
        if (request.codeFilter() != null) {
            body.put("code", request.codeFilter());
        }
        return body;
    }

    private Map<String, Object> partyBody(HycPageRequest request, java.util.Set<Integer> roles) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("pageNo", request.pageIndex());
        body.put("pageSize", request.pageSize());
        body.put("partyRoleTypeId", roles.stream().sorted().toList());
        if (request.codeFilter() != null) {
            body.put("code", request.codeFilter());
        }
        return body;
    }

    private <T> HycPage<T> postPage(
            HycConnectionSpec spec,
            String path,
            Map<String, Object> body,
            int pageIndex,
            int pageSize,
            PageParse<T> pageParser
    ) {
        return postPage(spec, tokenProvider.requireToken(spec), path, body, pageIndex, pageSize, pageParser, true);
    }

    @FunctionalInterface
    private interface PageParse<T> {
        HycPage<T> apply(String body, int pageIndex, int pageSize);
    }

    private <T> HycPage<T> postPage(
            HycConnectionSpec spec,
            String token,
            String path,
            Map<String, Object> body,
            int pageIndex,
            int pageSize,
            PageParse<T> pageParser,
            boolean allowTokenRetry
    ) {
        HycHttp.HttpReply reply = readWithRetry(spec, path, toJson(body), token);
        if (allowTokenRetry && tokenInvalid(reply)) {
            tokenProvider.invalidateAccess(spec, token);
            reply = readWithRetry(spec, path, toJson(body), tokenProvider.requireToken(spec));
        }
        if (!reply.is2xx()) {
            throw new HycBoundaryException("HTTP_" + reply.status(),
                    HycHttp.safePath(path) + ": Chanjet replied HTTP " + reply.status() + " " + summarize(reply));
        }
        return pageParser.apply(reply.body(), pageIndex, pageSize);
    }

    private HycHttp.HttpReply readWithRetry(HycConnectionSpec spec, String path, String bodyJson, String token) {
        int maxRetries = Math.max(0, spec.maxRetries());
        RuntimeException last = null;
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                HycHttp.HttpReply reply = http.post(base(spec) + path, businessHeaders(spec, token), bodyJson, spec.timeoutMs());
                if (reply.status() >= 500 && attempt < maxRetries) {
                    sleepBackoff(attempt);
                    continue;
                }
                return reply;
            } catch (HycSyncException ex) {
                last = ex;
                if (attempt < maxRetries) {
                    sleepBackoff(attempt);
                    continue;
                }
            }
        }
        throw last != null ? last : new HycSyncException("HYC_IO_ERROR", "Chanjet read failed");
    }

    private HycHttp.HttpReply authorizedGet(HycConnectionSpec spec, String path, boolean allowTokenRetry) {
        String token = tokenProvider.requireToken(spec);
        HycHttp.HttpReply reply = http.get(base(spec) + path, businessHeaders(spec, token), spec.timeoutMs());
        if (allowTokenRetry && tokenInvalid(reply)) {
            tokenProvider.invalidateAccess(spec, token);
            reply = http.get(base(spec) + path, businessHeaders(spec, tokenProvider.requireToken(spec)), spec.timeoutMs());
        }
        if (!reply.is2xx()) {
            throw new HycBoundaryException("HTTP_" + reply.status(),
                    HycHttp.safePath(path) + ": Chanjet replied HTTP " + reply.status());
        }
        return reply;
    }

    /** Platform said the token is void (401, 50112, or a token-related message on a failure envelope). */
    private boolean tokenInvalid(HycHttp.HttpReply reply) {
        if (reply.status() == 401) {
            return true;
        }
        if (reply.body() == null || reply.body().isBlank()) {
            return false;
        }
        try {
            var root = wire.readTree(reply.body(), "token-check");
            if (wire.isSuccess(root)) {
                return false;
            }
            String code = ChanjetWireParser.normalizedCode(wire.upstreamCode(root));
            if ("50112".equals(code) || "401".equals(code)) {
                return true;
            }
            return false;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private static Map<String, String> businessHeaders(HycConnectionSpec spec, String token) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("appKey", spec.appKey());
        headers.put("appSecret", spec.appSecret());
        headers.put("openToken", token);
        return headers;
    }

    private static String base(HycConnectionSpec spec) {
        String trimmed = spec.baseUrl().trim();
        return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }

    /** Short sanitized upstream summary (code + message), never the raw body. */
    private String summarize(HycHttp.HttpReply reply) {
        try {
            var root = wire.readTree(reply.body(), "summary");
            String code = ChanjetWireParser.normalizedCode(wire.upstreamCode(root));
            return code == null ? "" : "code=" + code;
        } catch (RuntimeException ex) {
            return "";
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            throw new HycSyncException("JSON_SERIALIZATION_ERROR", "Failed to serialize Chanjet request", ex);
        }
    }

    private static void sleepBackoff(int attempt) {
        long delayMs = Math.min(500L, 50L * (attempt + 1));
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
