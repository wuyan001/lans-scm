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
        String updatedAt,
        boolean lotCtrlEnabled
) {
    public HycGoodsRecord {
        usages = usages == null ? List.of() : List.copyOf(usages);
    }

    public HycGoodsRecord withLotCtrlEnabled(boolean flag) {
        return new HycGoodsRecord(inventoryCode, inventoryName, specification, barCode, unitName, categoryName,
                usages, taxRate, status, updatedAt, flag);
    }
}
