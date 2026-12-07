package com.lans.scm.util;

import cn.hutool.core.lang.Pair;
import cn.hutool.core.util.StrUtil;
import com.lans.scm.bean.OrderItem;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public class OrderUtils {


    /**获取订货金额*/
    public static   BigDecimal getOrderSum(List<OrderItem> list){
        BigDecimal bg_order_sum = new BigDecimal("0");
        for (OrderItem orderItem : list) {
//            bg_order_sum = bg_order_sum.add(OrderItemUtils.getItemOrderSumWithRatio(orderItem));
            if (orderItem.getBaseOrderCount() != null && orderItem.getBasePrice() != null){
                BigDecimal item_sum = orderItem.getBaseOrderCount().multiply(orderItem.getBasePrice());
                bg_order_sum = bg_order_sum.add(item_sum);
            }
        }
        return bg_order_sum;
    }


    public static Pair<BigDecimal,BigDecimal> getOrderPairSum(List<OrderItem> list){
        BigDecimal bg_order_sum = new BigDecimal("0");
        BigDecimal bg_order_actualsum = new BigDecimal("0");
        for (OrderItem orderItem : list) {
            bg_order_sum = bg_order_sum.add(OrderItemUtils.getItemOrderSumWithRatio(orderItem));
            bg_order_actualsum = bg_order_actualsum.add(OrderItemUtils.getItemActualSum(orderItem));
        }
        return new Pair<>(bg_order_sum, bg_order_actualsum);

    }
    public static BigDecimal getOrderYsSum(List<OrderItem> list){
        BigDecimal bg_total = new BigDecimal("0");
        for (OrderItem item : list) {
            if (!StrUtil.isEmptyIfStr(item.getActualCount()) && !StrUtil.isEmptyIfStr(item.getActualPrice())) {
                bg_total = bg_total.add(new BigDecimal(item.getActualCount()).multiply(new BigDecimal(item.getActualPrice())));
            }
        }
        return  bg_total.setScale(1, RoundingMode.HALF_UP);
    }

    public static BigDecimal getOrderZbGysSum(List<OrderItem> list){
        BigDecimal bg_total = new BigDecimal("0");
        for (OrderItem item : list) {
            if (!StrUtil.isEmptyIfStr(item.getOrderCount()) && !StrUtil.isEmptyIfStr(item.getGoodsPrice2())) {
                bg_total = bg_total.add(new BigDecimal(item.getOrderCount()).multiply(new BigDecimal(item.getGoodsPrice2())));
            }
        }
        return  bg_total.setScale(1, RoundingMode.HALF_UP);
    }
}
