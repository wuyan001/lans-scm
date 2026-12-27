package com.lans.scm.json;

import lombok.Data;

/**
 * 成本管控导入---缺失货品创建请求(每个缺失货品指定类别与基础单位)
 */
@Data
public class OrderUsageCreateGoodsReq {
    /**
     * 货品名称
     */
    private String goodsName;

    /**
     * 基础单位id(unit.id)
     */
    private Integer unitId;

    /**
     * 类别id(goodstype.id)
     */
    private Integer goodsTypeId;
}
