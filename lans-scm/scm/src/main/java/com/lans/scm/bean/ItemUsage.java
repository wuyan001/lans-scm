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
 * 菜品销售耗用主表
 *
 * @TableName item_usage
 */
@TableName(value = "item_usage")
@Data
public class ItemUsage implements Serializable {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 企业id
     */
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    /**
     * 门店(dept.id)，取当前登录账号 mdId，可为空
     */
    @TableField(value = "mdId")
    private Integer mdId;

    /**
     * 销售日期
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(value = "saleDate")
    private Date saleDate;

    /**
     * 菜品货品id
     */
    @TableField(value = "goodsId")
    private Integer goodsId;

    /**
     * 菜品名称
     */
    @TableField(value = "goodsName")
    private String goodsName;

    /**
     * 销售数量
     */
    @TableField(value = "saleCount")
    private BigDecimal saleCount;

    /**
     * 销售额(元)
     */
    @TableField(value = "saleAmount")
    private BigDecimal saleAmount;

    /**
     * 菜品收入(元)
     */
    @TableField(value = "goodsIncome")
    private BigDecimal goodsIncome;

    /**
     * 菜品优惠(元)
     */
    @TableField(value = "goodsDiscount")
    private BigDecimal goodsDiscount;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    private Date createTime;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "updateTime", fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
