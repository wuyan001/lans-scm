package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.math.BigDecimal;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName task_sc_rk
 */
@TableName(value ="task_sc_rk")
@Data
public class TaskScRk {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "goodsId")
    private Long goodsId;

    /**
     * 
     */
    @TableField(value = "goodsName")
    private String goodsName;

    /**
     * 
     */
    @TableField(value = "goodsUnit")
    private String goodsUnit;

    /**
     * 
     */
    @TableField(value = "goodsSpec")
    private String goodsSpec;

    @TableField(value = "orderItemSaleIds")
    private String orderItemSaleIds;

    @TableField(value = "orderSaleIds")
    private String orderSaleIds;
    /**
     * 
     */
    @TableField(value = "code")
    private String code;

    /**
     * 
     */
    @TableField(value = "count")
    private BigDecimal count;

    /**
     * 是否是序列产品
     */
    @TableField(value = "sn")
    private boolean sn;

    /**
     * 
     */
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 可用数量
     */
    @TableField(value = "canuseCount")
    private BigDecimal canuseCount;

    /**
     * 
     */
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    /**
     * 
     */
    @TableField(value = "inventoryName")
    private String inventoryName;

    /**
     * 
     */
    @TableField(value = "inventoryId")
    private Integer inventoryId;

    /**
     * 
     */
    @TableField(value = "taskId")
    private Long taskId;
    @TableField(value = "ptId")
    private Long ptId;
    @TableField(value = "ptmId")
    private Long ptmId;

    @TableField(exist = false)
    private String taskCode;
}