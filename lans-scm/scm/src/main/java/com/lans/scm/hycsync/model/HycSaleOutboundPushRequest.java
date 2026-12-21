package com.lans.scm.hycsync.model;

import java.util.List;

/**
 * Internal model of one LANS sales outbound to write back. {@code idempotencyKey} is the LANS
 * outbound code; on the wire it becomes the official {@code code}.
 */
public record HycSaleOutboundPushRequest(
        String bookId,
        String idempotencyKey,
        String lansSaleOrderCode,
        String hycOrderId,
        String hycOrderCode,
        String customerCode,
        String billToCustomerCode,
        String warehouseCode,
        String departmentCode,
        String billDate,
        String comments,
        List<HycSaleOutboundDetailPushRequest> details
) {
    public HycSaleOutboundPushRequest {
        details = details == null ? List.of() : List.copyOf(details);
    }

    public HycSaleOutboundPushRequest withDetails(List<HycSaleOutboundDetailPushRequest> replaced) {
        return new HycSaleOutboundPushRequest(bookId, idempotencyKey, lansSaleOrderCode, hycOrderId, hycOrderCode,
                customerCode, billToCustomerCode, warehouseCode, departmentCode, billDate, comments, replaced);
    }
}
