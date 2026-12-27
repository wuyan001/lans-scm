package com.lans.scm.json;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * BOM 导入结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BomImportResp {
    /**
     * 是否已导入完成
     */
    private boolean imported;

    /**
     * 导入的菜品数量
     */
    private int count;

    /**
     * 缺失的货品名称列表---非空时表示需要先创建缺失货品
     */
    private List<String> missingGoods;

    public static BomImportResp success(int count) {
        return new BomImportResp(true, count, null);
    }

    public static BomImportResp missing(List<String> missingGoods) {
        return new BomImportResp(false, 0, missingGoods);
    }
}
