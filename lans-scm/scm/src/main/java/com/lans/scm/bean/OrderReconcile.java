package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.math.BigDecimal;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.common.ReconcileOrderState;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName orders_reconcile
 */
@TableName(value ="orders_reconcile")
@Data
public class OrderReconcile {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "orderYsId")
    private Long orderYsId;

    @TableField(value = "orderPurchaseYsId")
    private Long orderPurchaseYsId;



    /**
     * 
     */
    @TableField(value = "ysTime")
    private String ysTime;

    /**
     * 
     */
    @TableField(value = "ysMoney")
    private BigDecimal ysMoney;



    /**
     * 创建时间
     */
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    private java.util.Date createTime;
    /**
     *
     */
    @TableField(value = "reconcileMoney")
    private BigDecimal reconcileMoney;

    /**
     * 
     */
    @TableField(value = "finishTime")
    private String finishTime;

    /**
     * 
     */
    @TableField(value = "billType")
    private Integer billType;

    @TableField(value = "count")
    private Integer count;




    @TableField(value = "orderYsCode")
    private String orderYsCode;

    /**
     * 对账状态
     */
    @TableField(value="reconcileState")
    private  int reconcileState = ReconcileOrderState.UNSTART;

    @TableField(value = "code")
    private String code;


    @TableField(value = "purchaseDeptId")
    private Integer purchaseDeptId;

    @TableField(value = "purchaseDeptName")
    private String purchaseDeptName;

    /**
     *
     */
    @TableField(value = "supplierId")
    private Integer supplierId;

    @TableField(value = "supplierName")
    private String supplierName;


    /**
     * 
     */
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    @TableField(exist = false)
    private List<OrderItemReconcile> list_items;
}