package com.lans.scm.hycsync.adapter;

import com.lans.scm.hycsync.config.HycSyncAutoConfig;
import com.lans.scm.hycsync.exception.HycSyncException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The single HTTP exit of the HYC module. One call, one attempt: no retry lives here, so the
 * outbound write path can guarantee a frozen request is sent exactly once. Failure messages never
 * carry the query string (the refresh token travels there) nor any body.
 */
@Slf4j
@Component
public class HycHttp {
    public record HttpReply(int status, String body) {
        @Override public String toString() { return "HttpReply[redacted]"; }

        public boolean is2xx() {
            return status >= 200 && status < 300;
        }
    }

    private final RestClient defaultRestClient;
    private final ConcurrentHashMap<Integer, RestClient> timeoutClients = new ConcurrentHashMap<>();

    public HycHttp(@Qualifier("hycRestClient") RestClient defaultRestClient) {
        this.defaultRestClient = defaultRestClient;
    }

    public HttpReply get(String url, Map<String, String> headers, int timeoutMs) {
        return exchange("GET", url, headers, null, timeoutMs);
    }

    public HttpReply post(String url, Map<String, String> headers, String bodyJson, int timeoutMs) {
        return exchange("POST", url, headers, bodyJson, timeoutMs);
    }

    public HttpReply exchange(String method, String url, Map<String, String> headers, String bodyJson, int timeoutMs) {
        String path = safePath(url);
        RestClient client = clientForTimeout(timeoutMs);
        try {
            RestClient.RequestBodySpec spec = client.method(org.springframework.http.HttpMethod.valueOf(method)).uri(URI.create(url))
                    .contentType(MediaType.APPLICATION_JSON);
            if (headers != null) {
                for (Map.Entry<String, String> h : headers.entrySet()) {
                    if (h.getValue() != null) {
                        spec = spec.header(h.getKey(), h.getValue());
                    }
                }
            }
            if (bodyJson != null) {
                spec = spec.body(bodyJson);
            }
            return spec.exchange((req, res) -> {
                byte[] bytes = res.getBody().readAllBytes();
                return new HttpReply(res.getStatusCode().value(), new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
            });
        } catch (ResourceAccessException ex) {
            log.warn("Chanjet call {} {} got no reply ({})", method, path, ex.getClass().getSimpleName());
            throw new HycSyncException("HYC_IO_ERROR", method + " " + path + ": no reply from Chanjet");
        } catch (RuntimeException ex) {
            if (ex.getCause() instanceof java.io.IOException) {
                log.warn("Chanjet call {} {} got no reply ({})", method, path, ex.getCause().getClass().getSimpleName());
                throw new HycSyncException("HYC_IO_ERROR", method + " " + path + ": no reply from Chanjet");
            }
            throw new HycSyncException("HYC_IO_ERROR", "Chanjet request failed");
        }
    }

    private RestClient clientForTimeout(int timeoutMs) {
        if (timeoutMs <= 0 || timeoutMs == HycSyncAutoConfig.DEFAULT_HTTP_TIMEOUT_MS) {
            return defaultRestClient;
        }
        return timeoutClients.computeIfAbsent(timeoutMs, t -> HycSyncAutoConfig.createRestClient(t, t));
    }

    /** Path without query string, for logs and error messages. */
    public static String safePath(String url) {
        try {
            URI uri = URI.create(url);
            return uri.getRawPath() == null ? url : uri.getRawPath();
        } catch (IllegalArgumentException ex) {
            return "?";
        }
    }
}
