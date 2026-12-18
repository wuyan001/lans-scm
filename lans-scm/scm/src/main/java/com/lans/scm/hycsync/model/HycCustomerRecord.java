package com.lans.scm.hycsync.model;

public record HycCustomerRecord(
        String customerCode,
        String customerName,
        String customerClass,
        String linkman,
        String mobile,
        String address,
        String remark,
        HycRecordStatus status,
        String updatedAt
) {
}
