package com.lans.scm.json;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class PurchaseInTransitInfo {
    private BigDecimal purchaseInTransitCount = new BigDecimal("0");//采购在途量
    private BigDecimal purchaseInTransitZyCount = new BigDecimal("0");//采购在途占用量
    private BigDecimal count_purchase_in_transit_available = new BigDecimal("0");//采购在途占用量
}
