package com.lans.scm.util;

import cn.hutool.core.util.StrUtil;
import com.lans.scm.bean.OrdersPurchase;

public class OrderStateUtils {

    //获取采购单来源
    public static String getOrderPurchaseFromType(OrdersPurchase order){
        //对应OrderPurchaseService中的getFromOrderCodes方法
        if (!StrUtil.isEmptyIfStr(order.getOrderSaleIds()) &&(!StrUtil.isEmptyIfStr(order.getPtmIds()) || !StrUtil.isEmptyIfStr(order.getPtIds())) ){
            return "销售订单/生产订单";
        }else if (!StrUtil.isEmptyIfStr(order.getOrderSaleIds())){
            return "销售订单";
        }else if (!StrUtil.isEmptyIfStr(order.getPtmIds()) ){
            return "主生产计划";
        }else if (!StrUtil.isEmptyIfStr(order.getPtIds())){
            return "独立计划";
        }else{
            return "手工创建"; //这里可能过不来--手工创建的销售订单
        }
    }
}
