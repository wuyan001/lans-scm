package com.lans.scm.json.mobile.xcx;

import lombok.Data;

@Data
public class GoodsChartBean {
    private long goodsId;
    private String goodsName;
    private String goodsSpec;
    private String ysUnit;//验收单位
    private String orderUnit;//订货单位
    private String actualAmount;//实收金额
    private String orderAmount;//订货金额
    private String orderCount;//订货量
    private String actualCount;//实收量
    private String dhCount;//订货次数
    private String jfRate;//交付率
    private String mdCount;//门店数

}
