package com.lans.scm.hycsync.auth;

import com.lans.scm.hycsync.adapter.HycHttp;
import com.lans.scm.hycsync.model.HycConnectionSpec;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The three Chanjet authentication endpoints. Only transport lives here: the two token replies
 * are parsed by two independent parsers in {@link com.lans.scm.hycsync.boundary.HycPayloadParser}
 * (generateToken: {@code result/value.accessToken}; refreshToken v2: {@code code/result.access_token}).
 * Response bodies are never logged.
 */
@Component
public class ChanjetAuthProtocol {
    public static final String PATH_GENERATE_TOKEN = "/v1/common/auth/selfBuiltApp/generateToken";
    public static final String PATH_REFRESH_TOKEN = "/auth/v2/refreshToken";
    public static final String PATH_RESEND_TICKET = "/auth/appTicket/resend";

    private final HycHttp http;

    public ChanjetAuthProtocol(HycHttp http) {
        this.http = http;
    }

    /** Header appKey/appSecret/Content-Type; body certificate (+ appTicket for the "high" level). */
    public HycHttp.HttpReply generateToken(HycConnectionSpec spec, String appTicket) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (appTicket != null && !appTicket.isBlank()) {
            body.put("appTicket", appTicket);
        }
        body.put("certificate", spec.certificate());
        return http.post(base(spec) + PATH_GENERATE_TOKEN, authHeaders(spec), Json.write(body), spec.timeoutMs());
    }

    /** GET with the refresh token in the query string; the URL itself is never logged. */
    public HycHttp.HttpReply refreshToken(HycConnectionSpec spec, String refreshToken) {
        String url = base(spec) + PATH_REFRESH_TOKEN
                + "?grantType=refresh_token&refreshToken=" + encode(refreshToken);
        return http.get(url, authHeaders(spec), spec.timeoutMs());
    }

    public HycHttp.HttpReply resendTicket(HycConnectionSpec spec) {
        return http.post(base(spec) + PATH_RESEND_TICKET, authHeaders(spec), "{}", spec.timeoutMs());
    }

    public static Map<String, String> authHeaders(HycConnectionSpec spec) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("appKey", spec.appKey());
        headers.put("appSecret", spec.appSecret());
        return headers;
    }

    static String base(HycConnectionSpec spec) {
        String trimmed = spec.baseUrl().trim();
        return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }

    private static String encode(String value) {
        return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8);
    }

    private static final class Json {
        private static final com.fasterxml.jackson.databind.ObjectMapper MAPPER = new com.fasterxml.jackson.databind.ObjectMapper();

        static String write(Object value) {
            try {
                return MAPPER.writeValueAsString(value);
            } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
                throw new IllegalStateException(ex);
            }
        }
    }
}
