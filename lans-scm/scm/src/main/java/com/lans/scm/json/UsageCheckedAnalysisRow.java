package com.lans.scm.json;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 耗用分析---盘点后分析行数据
 */
@Data
public class UsageCheckedAnalysisRow {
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
     * 期初库存(取开始日期时点最近一条流水的变动后数量)
     */
    private BigDecimal openingCount;

    /**
     * 期末库存(取结束日期时点最近一条流水的变动后数量)
     */
    private BigDecimal closingCount;

    /**
     * 采购量(申购量:order_item orderType=OrderType.YS 的 actualCount 累计)
     */
    private BigDecimal purchaseCount;

    /**
     * 理论消耗量(同一货品按 item_usage_detail.theoryCount 累计)
     */
    private BigDecimal theoryCount;

    /**
     * 实际消耗量 = 期初 + 采购量 - 期末
     */
    private BigDecimal actualCount;

    /**
     * 偏差量 = 实际消耗量 - 理论消耗量
     */
    private BigDecimal deviationCount;

    /**
     * 期初日期(yyyy-MM-dd,无流水时为空串)
     */
    private String openingDate;

    /**
     * 期末日期(yyyy-MM-dd,无流水时为空串)
     */
    private String closingDate;
}
