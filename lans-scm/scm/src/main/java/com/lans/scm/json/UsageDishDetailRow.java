package com.lans.scm.json;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 耗用分析---菜品详情行数据(某个货品对应的菜品及其理论消耗)
 */
@Data
public class UsageDishDetailRow {
    /**
     * 菜品货品id
     */
    private Integer dishGoodsId;

    /**
     * 菜品名称
     */
    private String dishGoodsName;

    /**
     * 销售数(区间内该菜品 saleCount 累计)
     */
    private BigDecimal saleCount;

    /**
     * 理论消耗数(区间内该菜品对应当前货品的 item_usage_detail.theoryCount 累计)
     */
    private BigDecimal theoryCount;
}
