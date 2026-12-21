package com.lans.scm.hycsync.port;

import com.lans.scm.hycsync.model.*;

import java.util.List;

/**
 * Chanjet OpenAPI port. Archives and sale orders are read-only (transient failures may be retried
 * by the adapter); the outbound write is sent exactly once and reports explicit rejection versus
 * unknown outcome through dedicated exceptions.
 */
public interface HycClient {
    HycAdapterMode adapterMode();

    /** Four-stage connection test: CONFIG → TOKEN → BOOK → PROBE. */
    HycConnectionTestResult testConnection(HycConnectionSpec spec);

    HycPage<HycGoodsRecord> fetchGoods(HycConnectionSpec spec, HycPageRequest request);

    HycPage<HycSupplierRecord> fetchSuppliers(HycConnectionSpec spec, HycPageRequest request);

    HycPage<HycWarehouseRecord> fetchWarehouses(HycConnectionSpec spec, HycPageRequest request);

    HycPage<HycCustomerRecord> fetchCustomers(HycConnectionSpec spec, HycPageRequest request);

    HycPage<HycSaleOrderRecord> fetchSaleOrders(HycConnectionSpec spec, HycPageRequest request);

    /** Official {@code orderItems[].id} of one sales order, matched to the list rows by the caller. */
    List<HycSaleOrderDetailRecord> fetchSaleOrderDetail(HycConnectionSpec spec, String orderId);

    /**
     * One {@code salesstockout/add} call.
     *
     * @throws com.lans.scm.hycsync.exception.HycOutboundRejectedException the platform explicitly refused
     * @throws com.lans.scm.hycsync.exception.HycOutboundUncertainException outcome unknown (timeout, 5xx, no id)
     */
    HycSaleOutboundAck pushSaleOutbound(HycConnectionSpec spec, HycSaleOutboundPushRequest request);

    /** Compensation query by voucher code (falls back to the external code); never re-sends. */
    List<HycSaleOutboundRecord> querySaleOutbounds(HycConnectionSpec spec, String voucherCode);
}
