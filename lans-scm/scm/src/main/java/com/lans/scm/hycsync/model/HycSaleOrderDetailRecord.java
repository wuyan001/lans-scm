package com.lans.scm.hycsync.model;

import java.math.BigDecimal;

/**
 * @param hycOrderDetailId official {@code orderItems[].id} of the sales-order detail query
 *                        (null when the detail lookup was unavailable)
 * @param warehouseCode    detail-level warehouse (may differ from the header warehouse)
 * @param taxPct           detail tax rate as returned by HYC (may be null)
 * @param freeGift         official free-gift flag
 */
public record HycSaleOrderDetailRecord(
        int lineNo,
        String inventoryCode,
        String unitName,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal amount,
        String hycOrderDetailId,
        String warehouseCode,
        BigDecimal taxPct,
        boolean freeGift
) {
    public HycSaleOrderDetailRecord withHycOrderDetailId(String id) {
        return new HycSaleOrderDetailRecord(lineNo, inventoryCode, unitName, quantity, unitPrice, amount,
                id, warehouseCode, taxPct, freeGift);
    }
}
