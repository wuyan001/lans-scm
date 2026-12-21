package com.lans.scm.hycsync.model;

public record HycSupplierRecord(
        String supplierCode,
        String supplierName,
        String supplierClass,
        String linkman,
        String mobile,
        String address,
        HycRecordStatus status,
        String updatedAt
) {
}
