package com.lans.scm.hycsync.boundary;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.databind.cfg.JsonNodeFeature;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.model.HycPage;
import com.lans.scm.hycsync.model.HycRecordStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;

/**
 * Chanjet OpenAPI wire-level helpers: the common response envelope, the {@code statusEnum}
 * shapes, the three date encodings and the number/string duality every archive uses.
 * <p>
 * Product and warehouse queries can return {@code errCode="000000"} with {@code success="true"}.
 * Write acknowledgements retain their own success criteria.
 */
@Component
public class ChanjetWireParser {
    public static final String OK_CODE = "openapi.e0000";
    public static final ZoneId ZONE_CN = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter TS_T = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final ObjectReader jsonReader;

    public ChanjetWireParser(ObjectMapper objectMapper) {
        this.jsonReader = objectMapper.reader()
                .with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
                .without(JsonNodeFeature.STRIP_TRAILING_BIGDECIMAL_ZEROES);
    }

    // ------------------------------------------------------------------ envelope

    public JsonNode readRoot(String rawJson, String endpoint) {
        if (rawJson == null || rawJson.isBlank()) {
            throw new HycBoundaryException("EMPTY_RESPONSE", endpoint + ": response body is blank");
        }
        JsonNode root;
        try {
            root = jsonReader.readTree(rawJson);
        } catch (JsonProcessingException ex) {
            throw new HycBoundaryException("MALFORMED_JSON", endpoint + ": invalid JSON payload");
        }
        if (root == null || !root.isObject()) {
            throw new HycBoundaryException("INVALID_ENVELOPE", endpoint + ": root payload must be a JSON object");
        }
        return root;
    }

    public JsonNode readTree(String rawJson, String endpoint) {
        if (rawJson == null || rawJson.isBlank()) {
            throw new HycBoundaryException("EMPTY_RESPONSE", endpoint + ": response body is blank");
        }
        try {
            JsonNode root = jsonReader.readTree(rawJson);
            if (root == null) {
                throw new HycBoundaryException("INVALID_ENVELOPE", endpoint + ": response body is not JSON");
            }
            return root;
        } catch (JsonProcessingException ex) {
            throw new HycBoundaryException("MALFORMED_JSON", endpoint + ": invalid JSON payload");
        }
    }

    public boolean isSuccess(JsonNode root) {
        JsonNode s = root.get("success");
        if (s == null || s.isNull()) {
            return false;
        }
        return s.asBoolean(false) || "true".equalsIgnoreCase(s.asText().trim());
    }

    /** Code check for the salesstockout/add acknowledgement. */
    public boolean codeOk(JsonNode root, boolean absentOk) {
        String code = firstText(root, "code", "errCode", "errorCode");
        if (code == null) {
            return absentOk;
        }
        return OK_CODE.equalsIgnoreCase(code.trim());
    }

    /** Throws when the envelope is not a success; the upstream code is kept, never the body. */
    public void requireSuccess(JsonNode root, String endpoint) {
        if (!isSuccess(root)) {
            throw responseError(endpoint, upstreamCode(root));
        }
        for (String field : List.of("code", "errCode", "errorCode")) {
            String code = text(root, field);
            if (code != null && !OK_CODE.equalsIgnoreCase(code) && !"000000".equals(code)) {
                throw responseError(endpoint, code);
            }
        }
    }

    private HycBoundaryException responseError(String endpoint, String code) {
        String safeCode = normalizedCode(code);
        if (safeCode == null) safeCode = "UNKNOWN";
        return new HycBoundaryException(
                "HYC_ERROR_" + safeCode,
                endpoint + ": HYC returned an error envelope (code=" + safeCode + ")"
        );
    }

    public String upstreamCode(JsonNode root) {
        if (root == null) {
            return null;
        }
        String code = firstText(root, "code", "errCode", "errorCode");
        if (code == null) {
            JsonNode error = root.get("error");
            if (error != null && error.isObject()) {
                code = firstText(error, "code");
            }
        }
        return code == null ? null : code.trim();
    }

    /** {@code data.rows} must be a present array; a missing array is a contract error, not an empty page. */
    public JsonNode requireRows(JsonNode root, String endpoint) {
        JsonNode data = root.get("data");
        if (data == null || !data.isObject()) {
            throw new HycBoundaryException("MISSING_DATA", endpoint + ": envelope data must be a JSON object");
        }
        JsonNode rows = data.get("rows");
        if (rows == null || !rows.isArray()) {
            throw new HycBoundaryException("MISSING_ROWS", endpoint + ": data.rows must be an array");
        }
        return rows;
    }

    public JsonNode dataObject(JsonNode root, String endpoint) {
        JsonNode data = root.get("data");
        if (data == null || !data.isObject()) {
            throw new HycBoundaryException("MISSING_DATA", endpoint + ": envelope data must be a JSON object");
        }
        return data;
    }

    /**
     * Official page envelope: {@code data.totalPage} drives {@code hasMore} when present, otherwise
     * a full page means there may be more.
     */
    public <T> HycPage<T> parsePage(
            String rawJson,
            String endpoint,
            int pageIndex,
            int pageSize,
            BiFunction<JsonNode, String, T> itemParser
    ) {
        JsonNode root = readRoot(rawJson, endpoint);
        requireSuccess(root, endpoint);
        JsonNode rows = requireRows(root, endpoint);
        List<T> items = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            JsonNode row = rows.get(i);
            String path = "data.rows[" + i + "]";
            if (row == null || !row.isObject()) {
                throw new HycBoundaryException("INVALID_ITEM", endpoint + ": " + path + " must be an object");
            }
            items.add(itemParser.apply(row, path));
        }
        JsonNode data = root.get("data");
        int totalPage = intOf(data, "totalPage", 0);
        long count = longOf(data, "count", items.size());
        boolean hasMore = totalPage > 0 ? pageIndex < totalPage : items.size() >= pageSize;
        return new HycPage<>(pageIndex, pageSize, count, hasMore, items);
    }

    // ------------------------------------------------------------------ field helpers

    public static String text(JsonNode node, String field) {
        if (node == null) {
            return null;
        }
        JsonNode v = node.get(field);
        if (v == null || v.isNull()) {
            return null;
        }
        String s = v.asText();
        return s == null || s.isBlank() ? null : s.trim();
    }

    public static String firstText(JsonNode node, String... fields) {
        if (node == null) {
            return null;
        }
        for (String f : fields) {
            String v = text(node, f);
            if (v != null) {
                return v;
            }
        }
        return null;
    }

    public static String requiredText(JsonNode node, String field, String path) {
        String v = text(node, field);
        if (v == null) {
            throw new HycBoundaryException("MISSING_FIELD", path + "." + field + " is required");
        }
        return v;
    }

    /** Official enum: a plain string, {@code {value,label}} or label-only {@code {label}}. */
    public static String enumValue(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isValueNode()) {
            String s = node.asText();
            return s == null || s.isBlank() ? null : s.trim();
        }
        if (node.isObject()) {
            String value = text(node, "value");
            if (value != null) {
                return value;
            }
            return text(node, "label");
        }
        return null;
    }

    public static HycRecordStatus status(JsonNode node, String path) {
        String raw = enumValue(node.get("statusEnum"));
        return HycRecordStatus.parse(raw, path + ".statusEnum");
    }

    /** Boolean that may arrive as a boolean, "true"/"false" or "1"/"0". */
    public static boolean boolOf(JsonNode node, String field) {
        JsonNode v = node == null ? null : node.get(field);
        if (v == null || v.isNull()) {
            return false;
        }
        if (v.isBoolean()) {
            return v.asBoolean();
        }
        if (v.isNumber()) {
            return v.asInt() != 0;
        }
        String s = v.asText();
        return "true".equalsIgnoreCase(s) || "1".equals(s);
    }

    public static int intOf(JsonNode node, String field, int fallback) {
        JsonNode v = node == null ? null : node.get(field);
        if (v == null || v.isNull()) {
            return fallback;
        }
        if (v.isNumber()) {
            return v.intValue();
        }
        try {
            return Integer.parseInt(v.asText().trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    public static long longOf(JsonNode node, String field, long fallback) {
        JsonNode v = node == null ? null : node.get(field);
        if (v == null || v.isNull()) {
            return fallback;
        }
        if (v.isNumber()) {
            return v.longValue();
        }
        try {
            return Long.parseLong(v.asText().trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    /** Decimal from a JSON number or a numeric string ("1.00000000"). */
    public static BigDecimal decimal(JsonNode node, String field, String path, boolean required) {
        JsonNode v = node == null ? null : node.get(field);
        if (v == null || v.isNull() || (v.isTextual() && v.asText().isBlank())) {
            if (required) {
                throw new HycBoundaryException("MISSING_FIELD", path + "." + field + " is required");
            }
            return null;
        }
        if (v.isNumber()) {
            return v.decimalValue();
        }
        try {
            return new BigDecimal(v.asText().trim());
        } catch (NumberFormatException ex) {
            throw new HycBoundaryException("INVALID_NUMBER", path + "." + field + " is not a valid decimal");
        }
    }

    public static String textOfNumber(JsonNode node, String field) {
        JsonNode v = node == null ? null : node.get(field);
        if (v == null || v.isNull()) {
            return null;
        }
        if (v.isNumber()) {
            return v.decimalValue().stripTrailingZeros().toPlainString();
        }
        String s = v.asText();
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** Positive (> 0) decimal, required. */
    public static BigDecimal positiveDecimal(JsonNode node, String field, String path) {
        BigDecimal d = decimal(node, field, path, true);
        if (d.compareTo(BigDecimal.ZERO) <= 0) {
            throw new HycBoundaryException("INVALID_NUMBER", path + "." + field + " must be > 0");
        }
        return d;
    }

    /** Non-negative (>= 0) decimal, required. */
    public static BigDecimal nonNegativeDecimal(JsonNode node, String field, String path) {
        BigDecimal d = decimal(node, field, path, true);
        if (d.compareTo(BigDecimal.ZERO) < 0) {
            throw new HycBoundaryException("INVALID_NUMBER", path + "." + field + " must be >= 0");
        }
        return d;
    }

    /**
     * Dates: {@code yyyy-MM-dd}, {@code yyyy-MM-dd HH:mm:ss}, ISO {@code yyyy-MM-ddTHH:mm:ss},
     * epoch milliseconds (number or numeric string). Never guesses: unparsable text is rejected.
     */
    public static LocalDate date(JsonNode node, String field, String path, boolean required) {
        LocalDateTime dt = dateTime(node, field, path, required);
        return dt == null ? null : dt.toLocalDate();
    }

    public static LocalDateTime dateTime(JsonNode node, String field, String path, boolean required) {
        JsonNode v = node == null ? null : node.get(field);
        if (v == null || v.isNull() || (v.isTextual() && v.asText().isBlank())) {
            if (required) {
                throw new HycBoundaryException("MISSING_FIELD", path + "." + field + " is required");
            }
            return null;
        }
        if (v.isNumber()) {
            return LocalDateTime.ofInstant(Instant.ofEpochMilli(v.longValue()), ZONE_CN);
        }
        String s = v.asText().trim();
        try {
            if (s.matches("[0-9]{12,}")) {
                return LocalDateTime.ofInstant(Instant.ofEpochMilli(Long.parseLong(s)), ZONE_CN);
            }
            if (s.length() == 10) {
                return LocalDate.parse(s).atStartOfDay();
            }
            String iso = s.replace(' ', 'T');
            if (iso.endsWith("Z") || iso.matches(".*[+-][0-9]{2}:[0-9]{2}")) {
                return java.time.OffsetDateTime.parse(iso).atZoneSameInstant(ZONE_CN).toLocalDateTime();
            }
            return LocalDateTime.parse(iso);
        } catch (DateTimeParseException | NumberFormatException ex) {
            // fall through
        }
        throw new HycBoundaryException("INVALID_DATE", path + "." + field + " is not a supported date");
    }

    /** Normalized {@code yyyy-MM-dd HH:mm:ss} stamp, or null when absent. */
    public static String stamp(JsonNode node, String... fields) {
        for (String f : fields) {
            JsonNode v = node == null ? null : node.get(f);
            if (v == null || v.isNull() || (v.isTextual() && v.asText().isBlank())) {
                continue;
            }
            LocalDateTime dt = dateTime(node, f, "row", false);
            if (dt != null) {
                return dt.format(TS);
            }
        }
        return null;
    }

    public static String normalizedCode(String raw) {
        if (raw == null) {
            return null;
        }
        return raw.matches("(?i)(openapi[.]e)?[0-9]{1,9}") ? raw.toUpperCase(Locale.ROOT) : null;
    }
}
