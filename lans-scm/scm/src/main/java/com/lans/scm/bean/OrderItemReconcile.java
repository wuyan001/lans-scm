package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.util.List;

import lombok.Data;

/**
 * 
 * @TableName order_item_reconcile
 */
@TableName(value ="order_item_reconcile")
@Data
public class OrderItemReconcile {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "ysItemId")
    private Long ysItemId;

    @TableField(value = "ysPurchaseItemId")
    private Long ysPurchaseItemId;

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

    @TableField(value = "supplierAgree")
    private boolean supplierAgree;

    @TableField(value = "purchaserAgree")
    private boolean purchaserAgree;



    /**
     * 
     */
    @TableField(value = "finishTime")
    private String finishTime;

    /**
     * 
     */
    @TableField(value = "orderId")
    private Long orderId;

    /**
     * 
     */
    @TableField(value = "orderYsId")
    private Long orderYsId;

    @TableField(value = "orderPurchaseId")
    private Long orderPurchaseId;

    /**
     * 
     */
    @TableField(value = "billType")
    private Integer billType;

    @TableField(value = "goodsId")
    private Integer goodsId;

    @TableField(value = "vs")
    private int vs;

    @TableField(value = "goodsName")
    private String goodsName;
    @TableField(value = "goodsUnit")
    private String goodsUnit;
    @TableField(value = "goodsSpec")
    private String goodsSpec;

    @TableField(value = "orderCount")
    private BigDecimal orderCount;
    @TableField(value = "purchaseCount")
    private BigDecimal purchaseCount;
    @TableField(value = "ysCount")
    private BigDecimal  ysCount;
    @TableField(value = "ysPrice")
    private BigDecimal  ysPrice;
    @TableField(value = "ysMoney")
    private BigDecimal  ysMoney;


    @TableField(value = "supplierId")
    private Integer supplierId;
    @TableField(value = "purchaseDeptId")
    private Integer purchaseDeptId;


    @TableField(exist = false)
    private int reconcileState;

    /**
     * 是否可选择:pc页面上使用
     * 验收单和对账单中的价格,实收量---一致
     */
    @TableField(exist = false)
    private  boolean originData;

    @TableField(exist = false)
    private String orderYsCode;

    @TableField(exist = false)
    private String supplierName;

    @TableField(exist = false)
    private String ysTime;




    /**
     * 对账是否有异议
     */
    @TableField(exist = false)
    private  boolean differentReconcile;

    @TableField(exist = false)
    private List<OrderItemReconcileDetail> list_details;
}