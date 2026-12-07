package com.lans.scm.util;

import cn.hutool.core.util.StrUtil;
import com.lans.scm.bean.OrdersPurchase;

public class OrderPurchaseState {

    public static final String PURCHASE_INIT = "未执行";
    public static final String PURCHASE_ALL = "全部生成采购";
    public static final String PURCHASE_PART = "部分生成采购";
    public static final String YS_INIT = "未验收";
    public static final String YS_PART = "部分验收";
    public static final String YS_ALL = "已验收";
    public static final String INV_INIT = "未入库";
    public static final String INV_ALL = "已入库";
    public static final String INV_PART = "部分入库";


    public static String getPurchaseCgType(OrdersPurchase order) {
//        if (order.getPurchaseCount() == 0) {
//            return PURCHASE_INIT;
//        } else if (order.getCount() != order.getPurchaseCount()) {
//            return PURCHASE_PART;
//        } else {
//            return PURCHASE_ALL;
//        }

        return "xxxxxx";
    }

    public static String getPurchaseState(OrdersPurchase order) {
        if (!StrUtil.isEmptyIfStr(order.getConvertNextOrderTime())){
            return "验收单";
        }else {
            return "未执行";
        }
    }

//    public static String getPurchaseYsState(OrdersPurchase order) {
//        if (!StrUtil.isEmptyIfStr(order.getConvertNextOrderTime())){
//            return INV_ALL;
//        }else {
//            return INV_INIT;
//        }
//    }

    public static String getPurchaseRukuState(OrdersPurchase order) {
        if (!StrUtil.isEmptyIfStr(order.getConvertNextOrderTime())){
            return INV_ALL;
        }else {
            return INV_INIT;
        }
    }
}
