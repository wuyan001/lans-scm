package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 菜品耗用明细表(理论耗用量)
 *
 * @TableName item_usage_detail
 */
@TableName(value = "item_usage_detail")
@Data
public class ItemUsageDetail implements Serializable {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * item_usage.id
     */
    @TableField(value = "usageId")
    private Long usageId;

    /**
     * 叶子物料货品id
     */
    @TableField(value = "goodsId")
    private Integer goodsId;

    /**
     * 物料名称
     */
    @TableField(value = "goodsName")
    private String goodsName;

    /**
     * 基础单位
     */
    @TableField(value = "unit")
    private String unit;

    /**
     * BOM 累计比例(路径各级 count 累乘)
     */
    @TableField(value = "bomRatio")
    private BigDecimal bomRatio;

    /**
     * 理论耗用量 = 销售数量 * 累计比例
     */
    @TableField(value = "theoryCount")
    private BigDecimal theoryCount;

    /**
     * 是否日配 1是 0否
     */
    @TableField(value = "daycare")
    private Integer daycare;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    private Date createTime;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
