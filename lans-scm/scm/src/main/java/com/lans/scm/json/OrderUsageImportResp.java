package com.lans.scm.json;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 成本管控导入结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderUsageImportResp {
    /**
     * 是否已导入完成
     */
    private boolean imported;

    /**
     * 导入条数
     */
    private int count;

    /**
     * 缺失的货品名称列表---非空时表示需要先创建缺失货品
     */
    private List<String> missingGoods;

    public static OrderUsageImportResp success(int count) {
        return new OrderUsageImportResp(true, count, null);
    }

    public static OrderUsageImportResp missing(List<String> missingGoods) {
        return new OrderUsageImportResp(false, 0, missingGoods);
    }
}
