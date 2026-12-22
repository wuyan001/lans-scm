package com.lans.scm.hycsync.boundary;

import com.fasterxml.jackson.databind.JsonNode;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.model.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Chanjet record parsers. Every method turns one official response into the internal model and
 * rejects anything that would force the sync to guess (missing code/unit/usage, blank rows,
 * non-numeric amounts). Envelope handling lives in {@link ChanjetWireParser}.
 */
@Component
public class HycPayloadParser {
    public static final Set<Integer> SUPPLIER_ROLES = Set.of(100101, 100400);
    public static final Set<Integer> CUSTOMER_ROLES = Set.of(100001, 100400);
    private static final String EP_TOKEN = "selfBuiltApp/generateToken";
    private static final String EP_REFRESH = "auth/v2/refreshToken";
    private static final String EP_PRODUCTS = "product/list";
    private static final String EP_PARTIES = "party/custvendor/query";
    private static final String EP_WAREHOUSES = "warehouse/list";
    private static final String EP_ORDERS = "salesorder/list";
    private static final String EP_ORDER_DETAIL = "salesorder/query";
    private static final String EP_STOCKOUT_ADD = "salesstockout/add";
    private static final String EP_STOCKOUT_LIST = "salesstockout/list";
    private static final String EP_BOOKS = "book/findByEnterpriseId";

    private final ChanjetWireParser wire;

    public HycPayloadParser(ChanjetWireParser wire) {
        this.wire = wire;
    }

    // ------------------------------------------------------------------ auth (two independent parsers)

    /**
     * {@code POST /v1/common/auth/selfBuiltApp/generateToken}: {@code result == true} and
     * {@code value.accessToken}. {@code expiresIn} may be a number or a numeric string.
     */
    public HycToken parseGeneratedToken(String rawJson) {
        JsonNode root = wire.readRoot(rawJson, EP_TOKEN);
        boolean result = root.path("result").isBoolean() ? root.path("result").asBoolean()
                : "true".equalsIgnoreCase(root.path("result").asText(""));
        if (!result) {
            throw authFailure(root, EP_TOKEN);
        }
        JsonNode value = root.get("value");
        if (value == null || !value.isObject()) {
            throw authFailure(root, EP_TOKEN);
        }
        String accessToken = ChanjetWireParser.requiredText(value, "accessToken", "value");
        long expiresIn = seconds(value, "expiresIn", 3600L);
        String refreshToken = ChanjetWireParser.text(value, "refreshToken");
        long refreshExpiresIn = seconds(value, "refreshExpiresIn", 0L);
        return new HycToken(
                accessToken,
                expiresIn,
                refreshToken,
                refreshExpiresIn,
                ChanjetWireParser.textOfNumber(value, "orgId"),
                ChanjetWireParser.textOfNumber(value, "userId")
        );
    }

    /**
     * {@code GET /auth/v2/refreshToken}: {@code code == "200"} and {@code result.access_token}.
     * Rotation: a new {@code refresh_token} replaces the old one atomically.
     */
    public HycToken parseRefreshedToken(String rawJson) {
        JsonNode root = wire.readRoot(rawJson, EP_REFRESH);
        String code = ChanjetWireParser.text(root, "code");
        if (code == null || !"200".equals(code.trim())) {
            throw authFailure(root, EP_REFRESH);
        }
        JsonNode result = root.get("result");
        if (result == null || !result.isObject()) {
            throw authFailure(root, EP_REFRESH);
        }
        String accessToken = ChanjetWireParser.requiredText(result, "access_token", "result");
        long expiresIn = seconds(result, "expires_in", 3600L);
        String refreshToken = ChanjetWireParser.text(result, "refresh_token");
        long refreshExpiresIn = seconds(result, "refresh_expires_in", 0L);
        return new HycToken(
                accessToken,
                expiresIn,
                refreshToken,
                refreshExpiresIn,
                ChanjetWireParser.textOfNumber(result, "org_id"),
                ChanjetWireParser.textOfNumber(result, "user_id")
        );
    }

    private HycBoundaryException authFailure(JsonNode root, String endpoint) {
        String code = wire.upstreamCode(root);
        String safe = ChanjetWireParser.normalizedCode(code);
        throw new HycBoundaryException(
                "AUTH_" + (safe == null ? "REJECTED" : safe),
                endpoint + ": Chanjet authentication was refused (code=" + (safe == null ? "UNKNOWN" : safe) + ")"
        );
    }

    private long seconds(JsonNode node, String field, long fallback) {
        JsonNode v = node.get(field);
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

    // ------------------------------------------------------------------ archives

    public HycPage<HycGoodsRecord> parseGoodsPage(String rawJson, int pageIndex, int pageSize) {
        return wire.parsePage(rawJson, EP_PRODUCTS, pageIndex, pageSize, this::parseGoodsItem);
    }

    public HycPage<HycSupplierRecord> parseSuppliersPage(String rawJson, int pageIndex, int pageSize) {
        PartyPage parts = parsePartyPage(rawJson, pageIndex, pageSize, SUPPLIER_ROLES);
        List<HycSupplierRecord> items = parts.rows().stream().map(p -> new HycSupplierRecord(
                p.code(), p.name(), p.className(), p.linkman(), p.mobile(), p.address(), p.status(), p.updatedAt()
        )).toList();
        return new HycPage<>(pageIndex, pageSize, parts.count(), parts.hasMore(), items);
    }

    public HycPage<HycCustomerRecord> parseCustomersPage(String rawJson, int pageIndex, int pageSize) {
        PartyPage parts = parsePartyPage(rawJson, pageIndex, pageSize, CUSTOMER_ROLES);
        List<HycCustomerRecord> items = parts.rows().stream().map(p -> new HycCustomerRecord(
                p.code(), p.name(), p.className(), p.linkman(), p.mobile(), p.address(), null, p.status(), p.updatedAt()
        )).toList();
        return new HycPage<>(pageIndex, pageSize, parts.count(), parts.hasMore(), items);
    }

    public HycPage<HycWarehouseRecord> parseWarehousesPage(String rawJson, int pageIndex, int pageSize) {
        return wire.parsePage(rawJson, EP_WAREHOUSES, pageIndex, pageSize, this::parseWarehouseItem);
    }

    public HycPage<HycSaleOrderRecord> parseSaleOrdersPage(String rawJson, int pageIndex, int pageSize) {
        return wire.parsePage(rawJson, EP_ORDERS, pageIndex, pageSize, this::parseSaleOrderItem);
    }

    public HycPage<HycSaleOutboundRecord> parseSaleOutboundsPage(String rawJson, int pageIndex, int pageSize) {
        return wire.parsePage(rawJson, EP_STOCKOUT_LIST, pageIndex, pageSize, this::parseSaleOutboundRow);
    }

    HycGoodsRecord parseGoodsItem(JsonNode n, String path) {
        String code = ChanjetWireParser.requiredText(n, "code", path);
        String name = ChanjetWireParser.requiredText(n, "name", path);
        JsonNode uom = n.get("baseUomId");
        if (uom == null || !uom.isObject()) {
            throw new HycBoundaryException("MISSING_FIELD", path + ".baseUomId is required");
        }
        String unit = ChanjetWireParser.requiredText(uom, "uomName", path + ".baseUomId");
        List<String> usages = new ArrayList<>(4);
        if (ChanjetWireParser.boolOf(n, "isSalable")) {
            usages.add("销售");
        }
        if (ChanjetWireParser.boolOf(n, "isPurchasable")) {
            usages.add("采购");
        }
        if (ChanjetWireParser.boolOf(n, "isMadeBySelf")) {
            usages.add("自制");
        }
        if (ChanjetWireParser.boolOf(n, "isConsumedByProd")) {
            usages.add("耗用");
        }
        if (usages.isEmpty()) {
            throw new HycBoundaryException("GOODS_USAGE_EMPTY", path + ": goods " + code + " has no usage flag");
        }
        JsonNode category = n.get("parentId");
        return new HycGoodsRecord(
                code,
                name,
                ChanjetWireParser.text(n, "specNo"),
                ChanjetWireParser.firstText(n, "productBarcode", "baseUomBarcode"),
                unit,
                category != null && category.isObject() ? ChanjetWireParser.text(category, "name") : null,
                usages,
                ChanjetWireParser.textOfNumber(n, "taxRate"),
                ChanjetWireParser.status(n, path),
                ChanjetWireParser.stamp(n, "lastUpdatedStamp", "updatedStamp"),
                ChanjetWireParser.boolOf(n, "lotCtrlEnabled")
        );
    }

    private record PartyRow(String code, String name, String className, String linkman, String mobile,
                            String address, HycRecordStatus status, String updatedAt) {
    }

    private record PartyPage(List<PartyRow> rows, long count, boolean hasMore) {
    }

    private PartyPage parsePartyPage(String rawJson, int pageIndex, int pageSize, Set<Integer> roles) {
        JsonNode root = wire.readRoot(rawJson, EP_PARTIES);
        wire.requireSuccess(root, EP_PARTIES);
        JsonNode rows = wire.requireRows(root, EP_PARTIES);
        List<PartyRow> items = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            JsonNode row = rows.get(i);
            String path = "data.rows[" + i + "]";
            if (row == null || !row.isObject()) {
                throw new HycBoundaryException("INVALID_ITEM", EP_PARTIES + ": " + path + " must be an object");
            }
            if (!roleMatches(row, roles)) {
                continue;
            }
            items.add(parseParty(row, path));
        }
        JsonNode data = root.get("data");
        int totalPage = ChanjetWireParser.intOf(data, "totalPage", 0);
        long count = ChanjetWireParser.longOf(data, "count", items.size());
        boolean hasMore = totalPage > 0 ? pageIndex < totalPage : rows.size() >= pageSize;
        return new PartyPage(items, count, hasMore);
    }

    /** Secondary role check: a row carrying a role outside the requested set is dropped. */
    private boolean roleMatches(JsonNode row, Set<Integer> roles) {
        JsonNode role = row.get("partyRoleTypeId");
        if (role == null || role.isNull()) {
            return true;
        }
        if (role.isObject()) {
            role = role.get("id");
            if (role == null || role.isNull()) {
                return true;
            }
        }
        int value;
        try {
            value = role.asInt();
        } catch (RuntimeException ex) {
            return true;
        }
        return roles.contains(value);
    }

    private PartyRow parseParty(JsonNode n, String path) {
        String code = ChanjetWireParser.requiredText(n, "code", path);
        String name = ChanjetWireParser.firstText(n, "name", "partyName");
        if (name == null) {
            throw new HycBoundaryException("MISSING_FIELD", path + ".name is required");
        }
        JsonNode category = n.get("partyCategory");
        String className = category != null && category.isObject() ? ChanjetWireParser.text(category, "name") : null;
        JsonNode contacts = n.get("custVendorContactList");
        String linkman = null;
        String mobile = null;
        String address = null;
        if (contacts != null && contacts.isArray()) {
            for (JsonNode c : contacts) {
                if (c == null || !c.isObject()) {
                    continue;
                }
                linkman = ChanjetWireParser.firstText(c, "contactName");
                if (linkman != null) {
                    mobile = ChanjetWireParser.firstText(c, "mobile", "telephone");
                    address = joinAddress(ChanjetWireParser.text(c, "address1"), ChanjetWireParser.text(c, "address2"));
                    break;
                }
            }
        }
        return new PartyRow(
                code,
                name,
                className,
                linkman,
                mobile,
                address,
                ChanjetWireParser.status(n, path),
                ChanjetWireParser.stamp(n, "lastUpdatedStamp", "updatedStamp")
        );
    }

    private static String joinAddress(String a, String b) {
        if (a == null) {
            return b;
        }
        return b == null ? a : a + " " + b;
    }

    HycWarehouseRecord parseWarehouseItem(JsonNode n, String path) {
        String code = ChanjetWireParser.requiredText(n, "code", path);
        String name = ChanjetWireParser.requiredText(n, "name", path);
        JsonNode category = n.get("warehouseCategoryId");
        String className = category != null && category.isObject() && ChanjetWireParser.text(category, "name") != null
                ? ChanjetWireParser.text(category, "name")
                : "未分类";
        JsonNode contact = n.get("warehouseContact");
        String linkman = null;
        String mobile = null;
        if (contact != null && contact.isObject()) {
            linkman = ChanjetWireParser.firstText(contact, "shipperName");
            mobile = ChanjetWireParser.firstText(contact, "shipperMobile");
        }
        return new HycWarehouseRecord(
                code,
                name,
                className,
                linkman,
                mobile,
                ChanjetWireParser.status(n, path),
                ChanjetWireParser.stamp(n, "lastUpdatedStamp", "updatedStamp")
        );
    }

    HycSaleOrderRecord parseSaleOrderItem(JsonNode n, String path) {
        JsonNode id = n.get("id");
        if (id == null || id.isNull() || id.asText().isBlank()) {
            throw new HycBoundaryException("MISSING_FIELD", path + ".id is required");
        }
        String orderId = id.asText().trim();
        String code = ChanjetWireParser.requiredText(n, "code", path);
        String status = ChanjetWireParser.enumValue(n.get("voucherStatusEnum"));
        if (status == null) {
            throw new HycBoundaryException("MISSING_FIELD", path + ".voucherStatusEnum is required");
        }
        String customerCode = ChanjetWireParser.requiredText(n, "soldToCustCode", path);
        JsonNode detailsNode = n.get("voucherDetailList");
        if (detailsNode == null || !detailsNode.isArray() || detailsNode.isEmpty()) {
            throw new HycBoundaryException("EMPTY_DETAILS", path + ".voucherDetailList must be a non-empty array");
        }
        List<HycSaleOrderDetailRecord> details = new ArrayList<>(detailsNode.size());
        Set<String> lineWarehouses = new java.util.LinkedHashSet<>();
        for (int i = 0; i < detailsNode.size(); i++) {
            JsonNode d = detailsNode.get(i);
            String dPath = path + ".voucherDetailList[" + i + "]";
            if (d == null || !d.isObject()) {
                throw new HycBoundaryException("INVALID_DETAIL", dPath + " must be an object");
            }
            String lineWarehouse = ChanjetWireParser.text(d, "warehouseCode");
            if (lineWarehouse != null) {
                lineWarehouses.add(lineWarehouse);
            }
            details.add(new HycSaleOrderDetailRecord(
                    i + 1,
                    ChanjetWireParser.requiredText(d, "productCode", dPath),
                    ChanjetWireParser.requiredText(d, "transUomName", dPath),
                    ChanjetWireParser.positiveDecimal(d, "transQty", dPath),
                    ChanjetWireParser.nonNegativeDecimal(d, "netPriceWithTax", dPath),
                    ChanjetWireParser.nonNegativeDecimal(d, "netAmountWithTax", dPath),
                    ChanjetWireParser.textOfNumber(d, "id"),
                    lineWarehouse,
                    ChanjetWireParser.decimal(d, "taxPct", dPath, false),
                    ChanjetWireParser.boolOf(d, "freeGift")
            ));
        }
        // Header warehouse may be absent in list replies: a single line warehouse is derived,
        // several different ones stay unresolved and are rejected downstream.
        String headerWarehouse = ChanjetWireParser.text(n, "warehouseCode");
        if (headerWarehouse == null && details.stream().allMatch(d -> d.warehouseCode() != null)) {
            headerWarehouse = lineWarehouses.size() == 1 ? lineWarehouses.iterator().next() : null;
        }
        return new HycSaleOrderRecord(
                orderId,
                code,
                status,
                customerCode,
                headerWarehouse,
                ChanjetWireParser.date(n, "bizDate", path, true),
                ChanjetWireParser.date(n, "expectedDeliveryDate", path, false),
                ChanjetWireParser.text(n, "comments"),
                null,
                details
        );
    }

    /**
     * {@code GET /salesorder/query/{id}/{bookid}}: returns the detail lines with their official
     * {@code orderItems[].id}. The caller matches them to the list rows by product code in order.
     */
    public List<HycSaleOrderDetailRecord> parseSaleOrderDetail(String rawJson) {
        JsonNode root = wire.readRoot(rawJson, EP_ORDER_DETAIL);
        wire.requireSuccess(root, EP_ORDER_DETAIL);
        JsonNode data = wire.dataObject(root, EP_ORDER_DETAIL);
        JsonNode items = data.get("orderItems");
        if (items == null || !items.isArray()) {
            throw new HycBoundaryException("MISSING_FIELD", EP_ORDER_DETAIL + ": data.orderItems must be an array");
        }
        List<HycSaleOrderDetailRecord> out = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            JsonNode it = items.get(i);
            String path = "data.orderItems[" + i + "]";
            if (it == null || !it.isObject()) {
                throw new HycBoundaryException("INVALID_DETAIL", path + " must be an object");
            }
            JsonNode id = it.get("id");
            String detailId = id == null || id.isNull() ? null : id.asText().trim();
            if (detailId == null || detailId.isBlank()) {
                throw new HycBoundaryException("MISSING_FIELD", path + ".id is required");
            }
            JsonNode product = it.get("product");
            String productCode = product != null && product.isObject() ? ChanjetWireParser.text(product, "code") : null;
            JsonNode uom = it.get("transUomId");
            JsonNode warehouse = it.get("warehouse");
            out.add(new HycSaleOrderDetailRecord(
                    i + 1,
                    productCode,
                    uom != null && uom.isObject() ? ChanjetWireParser.text(uom, "uomName") : null,
                    ChanjetWireParser.positiveDecimal(it, "transQty", path),
                    ChanjetWireParser.nonNegativeDecimal(it, "price", path),
                    ChanjetWireParser.nonNegativeDecimal(it, "amount", path),
                    detailId,
                    warehouse != null && warehouse.isObject() ? ChanjetWireParser.text(warehouse, "code") : null,
                    ChanjetWireParser.decimal(it, "taxPct", path, false),
                    ChanjetWireParser.boolOf(it, "isFreeGift")
            ));
        }
        return out;
    }

    // ------------------------------------------------------------------ write-back

    /** Official add acknowledgement: success envelope with {@code data.id}. */
    public HycSaleOutboundAck parseSaleOutboundAck(String rawJson) {
        JsonNode root = wire.readRoot(rawJson, EP_STOCKOUT_ADD);
        if ("false".equalsIgnoreCase(root.path("success").asText())) {
            throw rejected(root);
        }
        if (!wire.isSuccess(root) || !wire.codeOk(root, true)) {
            throw new HycBoundaryException("UNKNOWN_ACK", "Unrecognized outbound acknowledgement");
        }
        JsonNode data = root.get("data");
        JsonNode id = data == null ? null : data.get("id");
        if (id == null || id.isNull() || id.asText().isBlank()) {
            throw new HycBoundaryException("MISSING_BILL_ID", EP_STOCKOUT_ADD + ": success envelope without data.id");
        }
        return new HycSaleOutboundAck(id.asText().trim(), null, false);
    }

    /** Builds the explicit-rejection exception for a non-success add envelope (never includes the body). */
    public com.lans.scm.hycsync.exception.HycOutboundRejectedException rejected(String rawJson) {
        JsonNode root;
        try {
            root = wire.readTree(rawJson, EP_STOCKOUT_ADD);
        } catch (HycBoundaryException ex) {
            return new com.lans.scm.hycsync.exception.HycOutboundRejectedException("HYC_REJECTED", ex.getMessage());
        }
        return rejected(root);
    }

    private com.lans.scm.hycsync.exception.HycOutboundRejectedException rejected(JsonNode root) {
        String code = ChanjetWireParser.normalizedCode(wire.upstreamCode(root));

        StringBuilder sb = new StringBuilder(EP_STOCKOUT_ADD).append(": Chanjet refused the outbound");
        if (code != null) {
            sb.append(" (code=").append(code).append(")");
        }
        return new com.lans.scm.hycsync.exception.HycOutboundRejectedException(
                "HYC_REJECTED" + (code == null ? "" : "_" + code), sb.toString());
    }

    HycSaleOutboundRecord parseSaleOutboundRow(JsonNode n, String path) {
        JsonNode id = n.get("id");
        JsonNode details = n.get("voucherDetailList");
        List<HycSaleOutboundRecord.Line> lines = new ArrayList<>();
        if (details != null && details.isArray()) {
            for (JsonNode d : details) {
                if (d == null || !d.isObject()) {
                    continue;
                }
                lines.add(new HycSaleOutboundRecord.Line(
                        ChanjetWireParser.text(d, "productCode"),
                        ChanjetWireParser.text(d, "warehouseCode"),
                        ChanjetWireParser.decimal(d, "transQty", path, false),
                        ChanjetWireParser.decimal(d, "netAmountWithTax", path, false)
                ));
            }
        }
        return new HycSaleOutboundRecord(
                id == null || id.isNull() ? null : id.asText().trim(),
                ChanjetWireParser.text(n, "code"),
                ChanjetWireParser.text(n, "externalCode"),
                ChanjetWireParser.date(n, "bizDate", path, false),
                ChanjetWireParser.text(n, "soldToCustCode"),
                ChanjetWireParser.text(n, "soldToCustName"),
                ChanjetWireParser.textOfNumber(n, "refVoucherId"),
                ChanjetWireParser.text(n, "refVoucherCode"),
                ChanjetWireParser.enumValue(n.get("voucherStatusEnum")),
                ChanjetWireParser.enumValue(n.get("redBlueFlagEnum")),
                lines
        );
    }

    // ------------------------------------------------------------------ books

    /**
     * {@code GET /book/findByEnterpriseId}: a root-level array of {@code {tenant:{id,...}}}.
     * Returns the ids as text (64-bit safe).
     */
    public List<String> parseBookIds(String rawJson) {
        JsonNode root = wire.readTree(rawJson, EP_BOOKS);
        if (root == null || !root.isArray()) {
            throw new HycBoundaryException("INVALID_ENVELOPE", EP_BOOKS + ": root payload must be a JSON array");
        }
        List<String> ids = new ArrayList<>(root.size());
        for (JsonNode item : root) {
            JsonNode tenant = item == null ? null : item.get("tenant");
            JsonNode id = tenant == null ? null : tenant.get("id");
            if (id != null && !id.isNull()) {
                ids.add(id.asText().trim());
            }
        }
        return ids;
    }
}
