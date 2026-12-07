package com.lans.scm.json.mobile;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class OrderPlugBean {
    private Long id;
    private Long otherkey;
    private String orderNo;
    private String supplierName; //总部验收单使用
    private String planReceivingTime;
//    private String dkName;//总部销售单使用
    private Integer type; //与移动端对应----1：入库；2：出库，3：分拣  4:领料
    private String type_str = "验收入库单";//验收入库单--销售订单
    private String amount;
    private List<ItemBean> items = new ArrayList<>();


    private BigDecimal money;//上传回来的



    @Data
    public static class ItemBean {
        private Long id;
        private Long otherkey;
        private String foodName;
//        private String foodCode;
        private String orderCount;
        private String unit;
        private String unitWeight;
        private Long orderId;
        private Integer foodId;
//        private String foodTypeName;
        private String price;
//        private String remark;//下单时的备注
//        private String remark2;//收货时的备注
        private String spec;
//        private boolean hasDoubleCount;//既要重量又要数量
        private boolean manully_update_weight;//是否可以手动修改重量


        private String actualCount="0.0";  //实收量
        private String money="0.0";  //金额
        private String receiveDate="";//收货日期
        private String image_64;
        private String weightCount="";
        private List<String> images_64;

    }


}
