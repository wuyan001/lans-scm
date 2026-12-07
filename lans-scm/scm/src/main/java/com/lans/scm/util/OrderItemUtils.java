package com.lans.scm.util;

import cn.hutool.core.util.StrUtil;
import com.lans.scm.bean.OrderItem;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public class OrderItemUtils {
    public static BigDecimal getItemOrderCountWithRatio(OrderItem item ){
        //只能是计算订货金额时使用----因为供应商的价格是验收价格---不是订货价格
        return  new BigDecimal(item.getOrderCount()).multiply(item.getRatio());
    }

    public static BigDecimal getItemsOrderCountWithRatio(List<OrderItem> list){
        BigDecimal bg_order_count = new BigDecimal("0");
        for (OrderItem orderItem : list) {
            bg_order_count = bg_order_count.add(getItemOrderCountWithRatio(orderItem));
        }

        return  bg_order_count.setScale(1, RoundingMode.HALF_UP);
    }

    public static BigDecimal getItemsOrderCountWithoutRaito(List<OrderItem> list){
        BigDecimal bg_order_count = new BigDecimal("0");
        for (OrderItem orderItem : list) {
            bg_order_count = bg_order_count.add(new BigDecimal(orderItem.getOrderCount()));
        }

        return  bg_order_count.setScale(1, RoundingMode.HALF_UP);
    }


    public static BigDecimal getItemOrderSumWithRatio(OrderItem item){
        if (!StrUtil.isEmptyIfStr(item.getGoodsPrice()) && !StrUtil.isEmptyIfStr(item.getOrderCount())){
          return   getItemOrderCountWithRatio(item).multiply(new BigDecimal(item.getGoodsPrice())).setScale(1, RoundingMode.HALF_UP);
        } else{
            return  new BigDecimal("0");
        }
    }

    public static BigDecimal getItemZbOrderSumWithRatio(OrderItem item){
        if (!StrUtil.isEmptyIfStr(item.getGoodsPrice2()) && !StrUtil.isEmptyIfStr(item.getOrderCount())){
            return   getItemOrderCountWithRatio(item).multiply(new BigDecimal(item.getGoodsPrice2())).setScale(1, RoundingMode.HALF_UP);
        } else{
            return  new BigDecimal("0");
        }
    }

    public static BigDecimal getItemActualSum(OrderItem item){
        if (!StrUtil.isEmptyIfStr(item.getActualCount()) && !StrUtil.isEmptyIfStr(item.getActualPrice())){
            return   new BigDecimal(item.getActualCount()).multiply(new BigDecimal(item.getActualPrice())).setScale(1, RoundingMode.HALF_UP);
        } else{
            return  new BigDecimal("0");
        }
    }
    public static BigDecimal getItemDzSum(OrderItem item){
        if (!StrUtil.isEmptyIfStr(item.getDzPrice()) && !StrUtil.isEmptyIfStr(item.getActualCount())){
            return   new BigDecimal(item.getActualCount()).multiply(new BigDecimal(item.getDzPrice())).setScale(1, RoundingMode.HALF_UP);

        } else{
            return  new BigDecimal("0");
        }
    }


}
