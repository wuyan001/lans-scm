package com.lans.scm.hycsync.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.model.HycSaleOutboundDetailPushRequest;
import com.lans.scm.hycsync.model.HycSaleOutboundPushRequest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the official {@code POST /accounting/openapi/cc/salesstockout/add/{bookid}} body from the
 * internal outbound model. Deterministic: the same request always yields the same JSON, so the
 * frozen payload stored before sending is byte-identical to what goes on the wire.
 * <p>
 * Header and line fields follow the official field table: {@code bookid}, {@code bizDate},
 * {@code code} (the LANS outbound code), {@code bizTypeId} 100266, {@code redBlueFlagEnum} BLUE,
 * {@code noteTypeEnum} NO_INVOICE, {@code soldToCustCode}, {@code warehouseCode}, and per line
 * {@code productCode}, {@code warehouseCode}, {@code discount}, {@code taxPct}, {@code transQty},
 * {@code transUomName}, {@code price}, {@code amount}, {@code listPrice} plus the optional source
 * link {@code refBoName/refVoucherId/refDetailBoName/refVoucherDetailId}.
 */
public final class ChanjetSalesStockoutBuilder {
    public static final String BIZ_TYPE_ORDINARY_SALE = "100266";
    public static final String RED_BLUE_BLUE = "BLUE";
    public static final String NOTE_TYPE_NO_INVOICE = "NO_INVOICE";
    public static final String REF_BO_SALES_ORDER = "SalesOrder";
    public static final String REF_DETAIL_BO_SALES_ORDER = "SalesOrderDetail";

    private ChanjetSalesStockoutBuilder() {
    }

    public static Map<String, Object> toWireMap(HycSaleOutboundPushRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("bookid", request.bookId());
        body.put("bizDate", request.billDate());
        body.put("code", request.idempotencyKey());
        body.put("bizTypeId", BIZ_TYPE_ORDINARY_SALE);
        body.put("redBlueFlagEnum", RED_BLUE_BLUE);
        body.put("noteTypeEnum", NOTE_TYPE_NO_INVOICE);
        body.put("soldToCustCode", request.customerCode());
        body.put("billToCustCode", request.billToCustomerCode() != null ? request.billToCustomerCode() : request.customerCode());
        body.put("warehouseCode", request.warehouseCode());
        if (request.departmentCode() != null && !request.departmentCode().isBlank()) {
            body.put("departmentCode", request.departmentCode());
        }
        body.put("comments", request.comments() == null || request.comments().isBlank()
                ? "LANS sales outbound " + request.idempotencyKey()
                : request.comments());
        if (request.hycOrderId() != null && !request.hycOrderId().isBlank()) {
            body.put("refBoName", REF_BO_SALES_ORDER);
            body.put("refVoucherId", numericOrText(request.hycOrderId()));
        }
        List<Map<String, Object>> lines = new ArrayList<>(request.details().size());
        for (HycSaleOutboundDetailPushRequest d : request.details()) {
            Map<String, Object> line = new LinkedHashMap<>();
            line.put("productCode", d.inventoryCode());
            line.put("warehouseCode", d.warehouseCode());
            line.put("discount", plain(d.discount() == null ? BigDecimal.ONE : d.discount()));
            line.put("taxPct", plain(d.taxPct() == null ? BigDecimal.ZERO : d.taxPct()));
            line.put("transQty", plain(d.quantity()));
            line.put("transUomName", d.unitName());
            line.put("price", plain(d.unitPrice()));
            line.put("amount", plain(d.amount()));
            line.put("listPrice", plain(d.listPrice() == null ? d.unitPrice() : d.listPrice()));
            line.put("isFreeGift", d.freeGift());
            if (d.lotNo() != null && !d.lotNo().isBlank()) {
                line.put("inventoryLotNo", d.lotNo());
            }
            if (d.refVoucherDetailId() != null && !d.refVoucherDetailId().isBlank()
                    && request.hycOrderId() != null && !request.hycOrderId().isBlank()) {
                line.put("refBoName", REF_BO_SALES_ORDER);
                line.put("refVoucherId", numericOrText(request.hycOrderId()));
                line.put("refDetailBoName", REF_DETAIL_BO_SALES_ORDER);
                line.put("refVoucherDetailId", numericOrText(d.refVoucherDetailId()));
            }
            if (!d.serialNos().isEmpty()) {
                List<Map<String, Object>> serials = new ArrayList<>(d.serialNos().size());
                for (String sn : d.serialNos()) {
                    Map<String, Object> s = new LinkedHashMap<>();
                    s.put("serialNo", sn);
                    s.put("transQty", "1");
                    serials.add(s);
                }
                line.put("serialNoDetailList", serials);
            }
            lines.add(line);
        }
        body.put("detailList", lines);
        return body;
    }

    public static String toWireJson(ObjectMapper objectMapper, HycSaleOutboundPushRequest request) {
        try {
            return objectMapper.writeValueAsString(toWireMap(request));
        } catch (JsonProcessingException ex) {
            throw new HycSyncException("JSON_SERIALIZATION_ERROR", "Failed to serialize the Chanjet outbound request", ex);
        }
    }

    private static Object numericOrText(String value) {
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException ex) {
            return value.trim();
        }
    }

    private static String plain(BigDecimal value) {
        return value == null ? "0" : value.stripTrailingZeros().toPlainString();
    }
}
