package com.lans.scm.hycsync.model;

import java.util.List;

public record HycGoodsRecord(
        String inventoryCode,
        String inventoryName,
        String specification,
        String barCode,
        String unitName,
        String categoryName,
        List<String> usages,
        String taxRate,
        HycRecordStatus status,
        String updatedAt
) {
    public HycGoodsRecord {
        usages = List.copyOf(usages);
    }
}
