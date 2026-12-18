package com.lans.scm.hycsync.model;

import java.math.BigDecimal;

public record HycSaleOutboundDetailPushRequest(
        String inventoryCode,
        String warehouseCode,
        String unitName,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal amount
) {
}
