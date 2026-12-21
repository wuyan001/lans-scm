package com.lans.scm.hycsync.model;

import java.math.BigDecimal;

public record HycSaleOrderDetailRecord(
        int lineNo,
        String inventoryCode,
        String unitName,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal amount
) {
}
