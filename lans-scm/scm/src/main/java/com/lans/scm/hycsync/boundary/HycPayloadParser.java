package com.lans.scm.hycsync.boundary;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.databind.cfg.JsonNodeFeature;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.model.*;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

@Component
public class HycPayloadParser {
    private static final String SUCCESS_CODE = "200";
    private final ObjectReader jsonReader;

    public HycPayloadParser(ObjectMapper objectMapper) {
        this.jsonReader = objectMapper.reader()
                .with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
                .without(JsonNodeFeature.STRIP_TRAILING_BIGDECIMAL_ZEROES);
    }

    public HycToken parseToken(String rawJson) {
        JsonNode data = unwrapDataObject(rawJson, "auth/token");
        String openToken = requiredString(data, "openToken", "data.openToken");
        int expiresIn = requiredPositiveInt(data, "expiresIn", "data.expiresIn");
        return new HycToken(openToken, expiresIn);
    }

    public HycPage<HycGoodsRecord> parseGoodsPage(String rawJson) {
        return parsePage(rawJson, "goods/query", this::parseGoodsItem);
    }

    public HycPage<HycSupplierRecord> parseSuppliersPage(String rawJson) {
        return parsePage(rawJson, "suppliers/query", this::parseSupplierItem);
    }

    public HycPage<HycWarehouseRecord> parseWarehousesPage(String rawJson) {
        return parsePage(rawJson, "warehouses/query", this::parseWarehouseItem);
    }

    public HycPage<HycCustomerRecord> parseCustomersPage(String rawJson) {
        return parsePage(rawJson, "customers/query", this::parseCustomerItem);
    }

    public HycPage<HycSaleOrderRecord> parseSaleOrdersPage(String rawJson) {
        return parsePage(rawJson, "sale-orders/query", this::parseSaleOrderItem);
    }

    public HycSaleOutboundAck parseSaleOutboundAck(String rawJson) {
        JsonNode data = unwrapDataObject(rawJson, "sale-outbounds/create");
        String hycBillId = requiredString(data, "hycBillId", "data.hycBillId");
        String hycBillNo = requiredString(data, "hycBillNo", "data.hycBillNo");
        boolean duplicate = data.has("duplicate") && !data.get("duplicate").isNull() && data.get("duplicate").asBoolean();
        return new HycSaleOutboundAck(hycBillId, hycBillNo, duplicate);
    }

    private <T> HycPage<T> parsePage(String rawJson, String endpoint, BiFunction<JsonNode, String, T> itemParser) {
        JsonNode data = unwrapDataObject(rawJson, endpoint);
        int pageIndex = requiredPositiveInt(data, "pageIndex", "data.pageIndex");
        int pageSize = requiredPositiveInt(data, "pageSize", "data.pageSize");
        long totalCount = requiredNonNegativeLong(data, "totalCount", "data.totalCount");
        if (!data.has("hasMore") || !data.get("hasMore").isBoolean()) {
            throw new HycBoundaryException("INVALID_PAGE", endpoint + ": data.hasMore must be a boolean");
        }
        boolean hasMore = data.get("hasMore").asBoolean();
        JsonNode listNode = data.get("list");
        if (listNode == null || !listNode.isArray()) {
            throw new HycBoundaryException("INVALID_PAGE", endpoint + ": data.list must be an array");
        }
        List<T> items = new ArrayList<>(listNode.size());
        for (int i = 0; i < listNode.size(); i++) {
            JsonNode item = listNode.get(i);
            String path = "data.list[" + i + "]";
            if (item == null || !item.isObject()) {
                throw new HycBoundaryException("INVALID_ITEM", endpoint + ": " + path + " must be an object");
            }
            items.add(itemParser.apply(item, path));
        }
        return new HycPage<>(pageIndex, pageSize, totalCount, hasMore, items);
    }

    private HycGoodsRecord parseGoodsItem(JsonNode node, String path) {
        String inventoryCode = requiredString(node, "inventoryCode", path + ".inventoryCode");
        String inventoryName = requiredString(node, "inventoryName", path + ".inventoryName");
        String specification = optionalString(node, "specification");
        String barCode = optionalString(node, "barCode");
        String unitName = requiredString(node, "unitName", path + ".unitName");
        String categoryName = optionalString(node, "categoryName");
        List<String> usages = requiredStringList(node, "usages", path + ".usages");
        String taxRate = optionalString(node, "taxRate");
        HycRecordStatus status = HycRecordStatus.parse(optionalString(node, "status"), path + ".status");
        String updatedAt = optionalString(node, "updatedAt");
        return new HycGoodsRecord(
                inventoryCode,
                inventoryName,
                specification,
                barCode,
                unitName,
                categoryName,
                usages,
                taxRate,
                status,
                updatedAt
        );
    }

    private HycSupplierRecord parseSupplierItem(JsonNode node, String path) {
        return new HycSupplierRecord(
                requiredString(node, "supplierCode", path + ".supplierCode"),
                requiredString(node, "supplierName", path + ".supplierName"),
                requiredString(node, "supplierClass", path + ".supplierClass"),
                optionalString(node, "linkman"),
                optionalString(node, "mobile"),
                optionalString(node, "address"),
                HycRecordStatus.parse(optionalString(node, "status"), path + ".status"),
                optionalString(node, "updatedAt")
        );
    }

    private HycWarehouseRecord parseWarehouseItem(JsonNode node, String path) {
        return new HycWarehouseRecord(
                requiredString(node, "warehouseCode", path + ".warehouseCode"),
                requiredString(node, "warehouseName", path + ".warehouseName"),
                requiredString(node, "warehouseClass", path + ".warehouseClass"),
                optionalString(node, "linkman"),
                optionalString(node, "mobile"),
                HycRecordStatus.parse(optionalString(node, "status"), path + ".status"),
                optionalString(node, "updatedAt")
        );
    }

    private HycCustomerRecord parseCustomerItem(JsonNode node, String path) {
        return new HycCustomerRecord(
                requiredString(node, "customerCode", path + ".customerCode"),
                requiredString(node, "customerName", path + ".customerName"),
                optionalString(node, "customerClass"),
                optionalString(node, "linkman"),
                optionalString(node, "mobile"),
                optionalString(node, "address"),
                optionalString(node, "remark"),
                HycRecordStatus.parse(optionalString(node, "status"), path + ".status"),
                optionalString(node, "updatedAt")
        );
    }

    private HycSaleOrderRecord parseSaleOrderItem(JsonNode node, String path) {
        String orderId = requiredString(node, "orderId", path + ".orderId");
        String orderCode = requiredString(node, "orderCode", path + ".orderCode");
        String orderStatus = requiredString(node, "orderStatus", path + ".orderStatus");
        String customerCode = requiredString(node, "customerCode", path + ".customerCode");
        String warehouseCode = requiredString(node, "warehouseCode", path + ".warehouseCode");
        LocalDate orderDate = requiredDate(node, "orderDate", path + ".orderDate");
        LocalDate deliveryDate = optionalDate(node, "deliveryDate", path + ".deliveryDate");
        String remark = optionalString(node, "remark");
        String updatedAt = optionalString(node, "updatedAt");

        JsonNode detailsNode = node.get("details");
        if (detailsNode == null || !detailsNode.isArray() || detailsNode.isEmpty()) {
            throw new HycBoundaryException("EMPTY_DETAILS", path + ".details must be a non-empty array");
        }
        List<HycSaleOrderDetailRecord> details = new ArrayList<>(detailsNode.size());
        for (int i = 0; i < detailsNode.size(); i++) {
            JsonNode d = detailsNode.get(i);
            String dPath = path + ".details[" + i + "]";
            if (d == null || !d.isObject()) {
                throw new HycBoundaryException("INVALID_DETAIL", dPath + " must be an object");
            }
            int lineNo = d.has("lineNo") && !d.get("lineNo").isNull()
                    ? requiredPositiveInt(d, "lineNo", dPath + ".lineNo")
                    : i + 1;
            String inventoryCode = requiredString(d, "inventoryCode", dPath + ".inventoryCode");
            String unitName = requiredString(d, "unitName", dPath + ".unitName");
            BigDecimal quantity = requiredPositiveDecimal(d, "quantity", dPath + ".quantity");
            BigDecimal unitPrice = requiredNonNegativeDecimal(d, "unitPrice", dPath + ".unitPrice");
            BigDecimal amount = requiredNonNegativeDecimal(d, "amount", dPath + ".amount");
            details.add(new HycSaleOrderDetailRecord(lineNo, inventoryCode, unitName, quantity, unitPrice, amount));
        }
        return new HycSaleOrderRecord(
                orderId,
                orderCode,
                orderStatus,
                customerCode,
                warehouseCode,
                orderDate,
                deliveryDate,
                remark,
                updatedAt,
                details
        );
    }

    private JsonNode unwrapDataObject(String rawJson, String endpoint) {
        if (rawJson == null || rawJson.isBlank()) {
            throw new HycBoundaryException("EMPTY_RESPONSE", endpoint + ": response body is blank");
        }
        JsonNode root;
        try {
            root = jsonReader.readTree(rawJson);
        } catch (JsonProcessingException ex) {
            throw new HycBoundaryException("MALFORMED_JSON", endpoint + ": invalid JSON payload", ex);
        }
        if (root == null || !root.isObject()) {
            throw new HycBoundaryException("INVALID_ENVELOPE", endpoint + ": root payload must be a JSON object");
        }
        JsonNode codeNode = root.get("code");
        if (codeNode == null || codeNode.isNull()) {
            throw new HycBoundaryException("MISSING_CODE", endpoint + ": envelope code is missing");
        }
        String code = codeNode.asText().trim();
        if (!SUCCESS_CODE.equals(code)) {
            String safeCode = code.replaceAll("[^A-Za-z0-9_.-]", "");
            if (safeCode.isEmpty()) {
                safeCode = "UNKNOWN";
            }
            throw new HycBoundaryException(
                    "HYC_ERROR_" + safeCode,
                    endpoint + ": HYC returned non-200 code=" + safeCode
            );
        }
        JsonNode data = root.get("data");
        if (data == null || !data.isObject()) {
            throw new HycBoundaryException("MISSING_DATA", endpoint + ": envelope data must be a JSON object");
        }
        return data;
    }

    private String requiredString(JsonNode node, String field, String fieldPath) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull() || !value.isValueNode()) {
            throw new HycBoundaryException("MISSING_FIELD", fieldPath + " is required");
        }
        String text = value.asText().trim();
        if (text.isEmpty()) {
            throw new HycBoundaryException("BLANK_FIELD", fieldPath + " must not be blank");
        }
        return text;
    }

    private String optionalString(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        String text = value.asText().trim();
        return text.isEmpty() ? null : text;
    }

    private List<String> requiredStringList(JsonNode node, String field, String fieldPath) {
        JsonNode arr = node.get(field);
        if (arr == null || !arr.isArray() || arr.isEmpty()) {
            throw new HycBoundaryException("MISSING_FIELD", fieldPath + " must be a non-empty array");
        }
        List<String> out = new ArrayList<>(arr.size());
        for (int i = 0; i < arr.size(); i++) {
            JsonNode el = arr.get(i);
            if (el == null || !el.isTextual() || el.asText().isBlank()) {
                throw new HycBoundaryException("INVALID_FIELD", fieldPath + "[" + i + "] must be a non-blank string");
            }
            out.add(el.asText().trim());
        }
        return out;
    }

    private int requiredPositiveInt(JsonNode node, String field, String fieldPath) {
        int parsed = readExactInt(node, field, fieldPath);
        if (parsed <= 0) {
            throw new HycBoundaryException("INVALID_NUMBER", fieldPath + " must be > 0, got: " + parsed);
        }
        return parsed;
    }

    private long requiredNonNegativeLong(JsonNode node, String field, String fieldPath) {
        long parsed = readExactLong(node, field, fieldPath);
        if (parsed < 0) {
            throw new HycBoundaryException("INVALID_NUMBER", fieldPath + " must be >= 0, got: " + parsed);
        }
        return parsed;
    }

    private int readExactInt(JsonNode node, String field, String fieldPath) {
        return readIntegralNumber(node, field, fieldPath, Integer.MIN_VALUE, Integer.MAX_VALUE).intValueExact();
    }

    private long readExactLong(JsonNode node, String field, String fieldPath) {
        return readIntegralNumber(node, field, fieldPath, Long.MIN_VALUE, Long.MAX_VALUE).longValueExact();
    }

    private BigInteger readIntegralNumber(
            JsonNode node,
            String field,
            String fieldPath,
            long minInclusive,
            long maxInclusive
    ) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            throw new HycBoundaryException("MISSING_FIELD", fieldPath + " is required");
        }
        if (!value.isIntegralNumber()) {
            throw new HycBoundaryException(
                    "INVALID_NUMBER",
                    fieldPath + " must be an integer, got: " + value.asText()
            );
        }
        BigDecimal decimal = value.decimalValue();
        BigInteger exact;
        try {
            exact = decimal.toBigIntegerExact();
        } catch (ArithmeticException ex) {
            throw new HycBoundaryException(
                    "INVALID_NUMBER",
                    fieldPath + " must be a whole number, got: " + decimal.toPlainString(),
                    ex
            );
        }
        if (exact.compareTo(BigInteger.valueOf(minInclusive)) < 0
                || exact.compareTo(BigInteger.valueOf(maxInclusive)) > 0) {
            throw new HycBoundaryException(
                    "INVALID_NUMBER",
                    fieldPath + " is out of range, got: " + decimal.toPlainString()
            );
        }
        return exact;
    }

    private BigDecimal requiredPositiveDecimal(JsonNode node, String field, String fieldPath) {
        BigDecimal value = parseDecimal(node, field, fieldPath);
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new HycBoundaryException("INVALID_NUMBER", fieldPath + " must be > 0, got: " + value);
        }
        return value;
    }

    private BigDecimal requiredNonNegativeDecimal(JsonNode node, String field, String fieldPath) {
        BigDecimal value = parseDecimal(node, field, fieldPath);
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new HycBoundaryException("INVALID_NUMBER", fieldPath + " must be >= 0, got: " + value);
        }
        return value;
    }

    private BigDecimal parseDecimal(JsonNode node, String field, String fieldPath) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            throw new HycBoundaryException("MISSING_FIELD", fieldPath + " is required");
        }
        try {
            if (value.isNumber()) {
                return value.decimalValue();
            }
            if (value.isTextual() && !value.asText().isBlank()) {
                return new BigDecimal(value.asText().trim());
            }
        } catch (NumberFormatException ex) {
            throw new HycBoundaryException("INVALID_NUMBER", fieldPath + " is not a valid decimal", ex);
        }
        throw new HycBoundaryException("INVALID_NUMBER", fieldPath + " must be a valid decimal");
    }

    private LocalDate requiredDate(JsonNode node, String field, String fieldPath) {
        String text = requiredString(node, field, fieldPath);
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException ex) {
            throw new HycBoundaryException("INVALID_DATE", fieldPath + " must match yyyy-MM-dd, got: " + text, ex);
        }
    }

    private LocalDate optionalDate(JsonNode node, String field, String fieldPath) {
        String text = optionalString(node, field);
        if (text == null) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException ex) {
            throw new HycBoundaryException("INVALID_DATE", fieldPath + " must match yyyy-MM-dd, got: " + text, ex);
        }
    }
}
