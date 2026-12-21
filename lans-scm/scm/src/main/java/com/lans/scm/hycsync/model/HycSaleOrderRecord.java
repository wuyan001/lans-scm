package com.lans.scm.hycsync.model;

import java.time.LocalDate;
import java.util.List;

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
        details = List.copyOf(details);
    }
}
