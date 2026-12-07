package com.lans.scm.util;

import cn.hutool.core.lang.Pair;
import com.lans.scm.bean.InventoryItems;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class CostPriceUtils {
    public static Pair<BigDecimal, BigDecimal> updateAddCostPrice(InventoryItems inventoryItems, String newCount, String newPrice) {
        //只有入库需要计算---出库不需要计算

        //成本单价 = (成本单价*数量 + 当前商品价格*数量) / (数量+当前商品数量)
        //计算成本价格
        BigDecimal local_sum = new BigDecimal(inventoryItems.getCostPrice()).multiply(new BigDecimal(inventoryItems.getCount())).setScale(1, RoundingMode.HALF_UP);
        BigDecimal curr_item_sum = new BigDecimal(newPrice).multiply(new BigDecimal(newCount)).setScale(1, RoundingMode.HALF_UP);
        //总金额
        BigDecimal sum = local_sum.add(curr_item_sum);
        //总数量
        BigDecimal total_count = new BigDecimal(inventoryItems.getCount()).add(new BigDecimal(newCount)).setScale(2, RoundingMode.DOWN);
        //成本单价
        BigDecimal bg_cost;
        if (total_count.floatValue() != 0f) {
            bg_cost = sum.divide(total_count, 2, RoundingMode.HALF_UP);
        } else {
            bg_cost = new BigDecimal(0);
        }
        return new Pair<BigDecimal, BigDecimal>(total_count, bg_cost);
    }

    public static Pair<BigDecimal, BigDecimal> updateSubtractCostPrice(InventoryItems inventoryItems, String newCount, String newPrice) {
        //只有入库需要计算---出库不需要计算

        //成本单价 = (成本单价*数量 + 当前商品价格*数量) / (数量+当前商品数量)
        //计算成本价格
        BigDecimal local_sum = new BigDecimal(inventoryItems.getCostPrice()).multiply(new BigDecimal(inventoryItems.getCount())).setScale(1, RoundingMode.HALF_UP);
        BigDecimal curr_item_sum = new BigDecimal(newPrice).multiply(new BigDecimal(newCount)).setScale(1, RoundingMode.HALF_UP);
        //总金额
        BigDecimal sum = local_sum.subtract(curr_item_sum);
        //总数量
        BigDecimal total_count = new BigDecimal(inventoryItems.getCount()).subtract(new BigDecimal(newCount)).setScale(2, RoundingMode.DOWN);
        BigDecimal bg_cost;
        if (total_count.floatValue() != 0f) {
            bg_cost = sum.divide(total_count, 2, RoundingMode.HALF_UP);
        } else {
            bg_cost = new BigDecimal(0);
        }
        //成本单价
        return new Pair<BigDecimal, BigDecimal>(total_count, bg_cost);
    }

}
