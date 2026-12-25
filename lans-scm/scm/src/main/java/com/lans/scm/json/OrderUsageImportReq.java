package com.lans.scm.json;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.bean.ItemUsage;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.List;

/**
 * 成本管控 Excel 导入请求
 */
@Data
public class OrderUsageImportReq {
    /**
     * 销售日期
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private LocalDate saleDate;

    /**
     * 菜品销售数据行
     */
    private List<ItemUsage> list_items;

    /**
     * 导入方式---该日期已有销售数据时必填: add=直接追加不删旧数据, replace=删除该日期已有数据后重新插入
     */
    private String importMode;

    /**
     * 缺失货品创建信息---用户在缺失弹窗中确认创建后传入
     */
    private List<OrderUsageCreateGoodsReq> list_create_goods;
}
