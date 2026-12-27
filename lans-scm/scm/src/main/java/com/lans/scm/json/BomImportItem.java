package com.lans.scm.json;

import lombok.Data;

import java.math.BigDecimal;

/**
 * BOM 导入---单行原料数据
 */
@Data
public class BomImportItem {
    /**
     * 菜名(BOM父级货品名称)
     */
    private String goodsName;

    /**
     * 类型(主料/辅料/调料)---仅展示,bom_item 无此字段,导入时忽略
     */
    private String materialType;

    /**
     * 原料名称(BOM子项物料名称)
     */
    private String materialName;

    /**
     * 份量---为空时按1处理
     */
    private BigDecimal count;
}
