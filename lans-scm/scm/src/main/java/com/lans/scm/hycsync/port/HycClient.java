package com.lans.scm.hycsync.port;

import com.lans.scm.hycsync.model.*;

public interface HycClient {
    HycAdapterMode adapterMode();

    HycConnectionTestResult testConnection(HycConnectionSpec spec);

    HycPage<HycGoodsRecord> fetchGoods(HycConnectionSpec spec, HycPageRequest request);

    HycPage<HycSupplierRecord> fetchSuppliers(HycConnectionSpec spec, HycPageRequest request);

    HycPage<HycWarehouseRecord> fetchWarehouses(HycConnectionSpec spec, HycPageRequest request);

    HycPage<HycCustomerRecord> fetchCustomers(HycConnectionSpec spec, HycPageRequest request);

    HycPage<HycSaleOrderRecord> fetchSaleOrders(HycConnectionSpec spec, HycPageRequest request);

    HycSaleOutboundAck pushSaleOutbound(HycConnectionSpec spec, HycSaleOutboundPushRequest request);
}
