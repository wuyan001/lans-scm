package com.lans.scm.json.mobile.xcx;

import lombok.Data;

@Data
public class ZbSupplierOrderPojo {
    private String puchaseName;//采购方名称
    private String itemCount;//品种数量
    private String money;//金额
    private boolean exterpurchase;//门店->配送中心->总部供应商   ;  否则就是配送中心直接下给总部供应商的
    private long mdCount;//门店数
    private String orderIds;//对应的orderId--或者orderIds
    private String plainTime;
    private String billcode;
    private long count_weight_back;//已验收数量
    private float percent_weight_back;//已验收百分比
}
