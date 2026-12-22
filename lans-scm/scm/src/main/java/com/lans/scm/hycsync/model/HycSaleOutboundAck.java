package com.lans.scm.hycsync.model;

/**
 * Acknowledgement of {@code salesstockout/add}.
 * <ul>
 *   <li>{@code hycBillId} – official {@code data.id}; the only identifier the add response provides.</li>
 *   <li>{@code hycBillNo} – HYC voucher number when it could be confirmed (add does not return it; the
 *       compensation query fills it in). Never the LANS outbound code.</li>
 * </ul>
 */
public record HycSaleOutboundAck(
        String hycBillId,
        String hycBillNo,
        boolean duplicate
) {
}
