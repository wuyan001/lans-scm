package com.lans.scm.hycsync.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * One outbound line in LANS terms. The official wire shape is produced by
 * {@code ChanjetSalesStockoutBuilder}, never by serializing this record.
 *
 * @param listPrice            official {@code listPrice} (报价), defaults to the unit price when absent
 * @param discount             official {@code discount} rate ("1" = no discount)
 * @param taxPct               official {@code taxPct}
 * @param lotNo                batch number when the goods is lot-controlled in HYC
 * @param serialNos            serial numbers of the line (empty for non-SN goods)
 * @param refVoucherDetailId   HYC sales-order detail id ({@code refVoucherDetailId})
 * @param freeGift             official {@code isFreeGift}
 */
public record HycSaleOutboundDetailPushRequest(
        String inventoryCode,
        String warehouseCode,
        String unitName,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal amount,
        BigDecimal listPrice,
        BigDecimal discount,
        BigDecimal taxPct,
        String lotNo,
        List<String> serialNos,
        String refVoucherDetailId,
        boolean freeGift
) {
    public HycSaleOutboundDetailPushRequest {
        serialNos = serialNos == null ? List.of() : List.copyOf(serialNos);
    }

    public HycSaleOutboundDetailPushRequest withRefVoucherDetailId(String refVoucherDetailId) {
        return new HycSaleOutboundDetailPushRequest(inventoryCode, warehouseCode, unitName, quantity, unitPrice,
                amount, listPrice, discount, taxPct, lotNo, serialNos, refVoucherDetailId, freeGift);
    }
}
