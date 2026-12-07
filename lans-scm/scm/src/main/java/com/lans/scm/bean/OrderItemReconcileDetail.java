package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 *
 * @TableName order_item_reconcile_detail
 */
@TableName(value = "order_item_reconcile_detail")
@Data
public class OrderItemReconcileDetail {
    /**
     *
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     *
     */
    @TableField(value = "reconcileItemId")
    private Long reconcileItemId;


    /**
     *
     */
//    @TableField(value = "supplierId")
//    private Integer supplierId;
//
//    @TableField(value = "supplierName")
//    private String supplierName;

    @TableField(value = "ps")
    private String ps;


//    @TableField(value = "purchaseDeptId")
//    private Integer purchaseDeptId;
//
//    @TableField(value = "purchaseDeptName")
//    private String purchaseDeptName;

    @TableField(value = "uname")
    private String uname;

    @TableField(value = "uid")
    private Integer uid;

    /**
     *
     */
//    @TableField(value = "billType")
//    private Integer billType;

    /**
     *
     */
    @TableField(value = "price")
    private BigDecimal price;

    /**
     *
     */
    @TableField(value = "count")
    private BigDecimal count;

    /**
     *
     */
    @TableField(value = "money")
    private BigDecimal money;

    /**
     * 创建时间
     */
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private java.util.Date createTime;
}