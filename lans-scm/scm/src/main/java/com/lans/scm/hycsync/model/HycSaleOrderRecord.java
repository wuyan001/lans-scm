package com.lans.scm.hycsync.model;

import java.time.LocalDate;
import java.util.List;

/**
 * @param orderId      official {@code id} of the sales order (kept as text: 64-bit ids exceed JS safe integers)
 * @param orderStatus  raw official {@code voucherStatusEnum} value (EFFECTIVE, SUBMITTED, CLOSED, ...)
 * @param warehouseCode header warehouse; may be null when only the lines carry one
 */
public record HycSaleOrderRecord(
        String orderId,
        String orderCode,
        String orderStatus,
        String customerCode,
        String warehouseCode,
        LocalDate orderDate,
        LocalDate deliveryDate,
        String remark,
        String updatedAt,
        List<HycSaleOrderDetailRecord> details
) {
    public HycSaleOrderRecord {
        details = details == null ? List.of() : List.copyOf(details);
    }

    public HycSaleOrderRecord withDetails(List<HycSaleOrderDetailRecord> replaced) {
        return new HycSaleOrderRecord(orderId, orderCode, orderStatus, customerCode, warehouseCode, orderDate,
                deliveryDate, remark, updatedAt, replaced);
    }
}
