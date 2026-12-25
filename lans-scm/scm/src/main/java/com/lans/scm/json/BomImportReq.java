package com.lans.scm.json;

import lombok.Data;

import java.util.List;

/**
 * BOM 导入请求
 */
@Data
public class BomImportReq {
    /**
     * Excel 解析后的 BOM 原料行
     */
    private List<BomImportItem> list_items;

    /**
     * 缺失货品创建信息---用户在缺失弹窗中确认创建后传入
     */
    private List<BomCreateGoodsReq> list_create_goods;
}
