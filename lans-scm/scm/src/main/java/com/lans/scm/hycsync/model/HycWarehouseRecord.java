package com.lans.scm.hycsync.model;

public record HycWarehouseRecord(
        String warehouseCode,
        String warehouseName,
        String warehouseClass,
        String linkman,
        String mobile,
        HycRecordStatus status,
        String updatedAt
) {
}
