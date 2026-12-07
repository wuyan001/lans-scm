package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.math.BigDecimal;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName task_goods_ll
 */
@TableName(value ="task_ll")
@Data
public class TaskLl {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "goodsName")
    private String goodsName;

    /**
     * 
     */
    @TableField(value = "unit")
    private String unit;

    /**
     * 
     */
    @TableField(value = "spec")
    private String spec;

    /**
     * 
     */
    @TableField(value = "goodsId")
    private Long goodsId;

    /**
     * 
     */
    @TableField(value = "taskId")
    private Long taskId;

    /**
     * 
     */
    @TableField(value = "ptmId")
    private Long ptmId;

    /**
     * 
     */
    @TableField(value = "ptId")
    private Long ptId;

    /**
     * 
     */
    @TableField(value = "ptiId")
    private Long ptiId;

    @TableField(value = "orderItemSaleIds")
    private String orderItemSaleIds;

    @TableField(value = "orderSaleIds")
    private String orderSaleIds;

    /**
     * 
     */
    @TableField(value = "count")
    private BigDecimal count;

    @TableField(value = "lyCount")
    private BigDecimal lyCount;

    /**
     * 
     */
    @TableField(value = "code")
    private String code;


    @TableField(value = "createTime", fill = FieldFill.INSERT)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 
     */
    @TableField(value = "createBy",fill = FieldFill.INSERT)
    private String createBy;


    /**
     * 
     */
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;
}