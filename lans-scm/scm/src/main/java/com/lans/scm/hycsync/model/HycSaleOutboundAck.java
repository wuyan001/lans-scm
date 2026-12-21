package com.lans.scm.hycsync.model;

public record HycSaleOutboundAck(
        String hycBillId,
        String hycBillNo,
        boolean duplicate
) {
}
