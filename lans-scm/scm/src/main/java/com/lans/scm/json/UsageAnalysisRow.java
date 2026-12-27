package com.lans.scm.json;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 耗用分析---未盘点前分析行数据
 */
@Data
public class UsageAnalysisRow {
    /**
     * 货品id
     */
    private Integer goodsId;

    /**
     * 货品名称
     */
    private String goodsName;

    /**
     * 规格
     */
    private String spec;

    /**
     * 单位
     */
    private String unit;

    /**
     * 理论耗用量(同一货品按 item_usage_detail.theoryCount 累计)
     */
    private BigDecimal theoryCount;

    /**
     * 采购量(申购量:order_item orderType=OrderType.YS 的 actualCount 累计)
     */
    private BigDecimal purchaseCount;

    /**
     * 领用量---daycare=1 时等于采购量,daycare=0 时取 order_item_pick 的 actualCount 累计
     */
    private BigDecimal pickCount;

    /**
     * 退料量---当前默认 0
     */
    private BigDecimal returnCount;

    /**
     * 实际消耗量 = 领用量 - 退料量
     */
    private BigDecimal actualCount;

    /**
     * 偏差量 = 实际消耗量 - 理论耗用量
     */
    private BigDecimal deviationCount;

    /**
     * 是否日配 1是 0否
     */
    private Integer daycare;
}
