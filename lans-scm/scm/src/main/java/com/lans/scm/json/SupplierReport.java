package com.lans.scm.json;


import com.lans.scm.bean.OrderItem;
import lombok.Data;

import java.util.List;

@Data
public class SupplierReport {
    private long supplierId2;
    private String supplierName2;
    private String money;//验收金额
    private long   count;//验收数量
    private String orderMoney;
    private long orderCount;
    private List<OrderItem> list_items;
}
