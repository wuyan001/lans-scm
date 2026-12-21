package com.lans.scm.hycsync.model;

import java.util.List;

public record HycSaleOutboundPushRequest(
        String bookId,
        String idempotencyKey,
        String lansOutboundCode,
        String lansSaleOrderCode,
        String hycOrderId,
        String hycOrderCode,
        String customerCode,
        String billDate,
        List<HycSaleOutboundDetailPushRequest> details
) {
    public HycSaleOutboundPushRequest {
        details = List.copyOf(details);
    }
}
