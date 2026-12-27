package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.common.DeliveryType;
import com.lans.scm.common.PayState;
import com.lans.scm.common.PurchaseType;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName orders_purchase
 */
@TableName(value ="orders_purchase")
@Data
public class OrdersPurchase {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "code")
    private String code;

    /**
     * 
     */
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 
     */
    @TableField(value = "createBy", fill = FieldFill.INSERT)
    private String createBy;



    /**
     * 1.采购申请单
     * 2.采购订单
     * 3.采购入库单
     */
    @TableField(value = "type")
    private int type = PurchaseType.request;



    /**
     * 关联的销售出库单ids
     */
    @TableField(value = "orderSaleIds")
    private String orderSaleIds;
    @TableField(value = "orderItemSaleIds")
    private String orderItemSaleIds;


    /**
     * 关联的要货单
     */
//    @TableField(value = "orderYhIds")
//    private String orderYhIds;
//    @TableField(value = "orderItemYhIds")
//    private String orderItemYhIds;

    /**
     * 采购订单的父级--采购申请单
     * 一个采购申请单----会依据供应商分成多个采购订单
     */
    @TableField(value = "pids")
    private String pids;

    /**
     * 一对一采购验收单使用
     * 总部采购验收详单------总部采购详单
     * 门店采购验收详单-----总部采购详单
     */
    @TableField(value = "relationId")
    private Long relationId;

    /**
     * 供应商id
     */
    @TableField(value = "supplierId")
    private Integer supplierId;

    @TableField(value = "orderReconcileId")
    private Long orderReconcileId;

    /**
     * 付款状态:0未付款,1部分付款,2已付款
     */
    @TableField(value = "payState")
    private int payState = PayState.UNPAID;

    /**
     * 累计已付金额(采购验收单)
     */
    @TableField(value = "paidSum")
    private BigDecimal paidSum = BigDecimal.ZERO;



    /**
     * 
     */
    @TableField(value = "supplierName")
    private String supplierName;

    /**
     * 入库仓库
     */
//    @TableField(value = "inventoryName")
//    private String inventoryName;
//
//    /**
//     *
//     */
//    @TableField(value = "inventoryId")
//    private Integer inventoryId;



    /**
     * 
     */
    @TableField(value = "ps")
    private String ps;

    @TableField(value = "deliveryType")
//    private int deliveryType = DeliveryType.NOSETTING;
    private int deliveryType = DeliveryType.ZHISONG;

    /**
     * 
     */
    @TableField(value = "linkman")
    private String linkman;

    /**
     * 
     */
    @TableField(value = "linkphone")
    private String linkphone;

    /**
     * 收货地址
     */
    @TableField(value = "receiveAddress")
    private String receiveAddress;



    /**
     * 到货时间
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(value = "plainTime")
    private Date plainTime;





    @TableField(value = "count")
    private int count;

    @TableField(value = "sum")
    private BigDecimal sum;

    @TableField(value = "ysSum")
    private BigDecimal ysSum;
    @TableField(value = "ysTime")
    private String ysTime;
    @TableField(value = "ysCount")
    private int ysCount = 0;

//    @TableField(value = "ysDeptId")
//    private Integer ysDeptId;

    @TableField(value = "ptmId")
    private Long ptmId;
    @TableField(value = "ptId")
    private Long ptId;

    /**
     * 采购申请单---只有ptId,ptmId
     * 采购订单,采购入库单--使用ptmIds,ptIds---因为这些单子都会进行合并
     */
    @TableField(value = "ptmIds")
    private String ptmIds;
    @TableField(value = "ptIds")
    private String ptIds;

    /**
     * 来源
     */
    @TableField(value = "fromType")
    private String fromType;


//    @TableField(value = "enterpriseId",fill = FieldFill.INSERT)
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    /**
     * 采购申请单--是否都完成供应商匹配了
     */
//    @TableField(value = "allToPurchase")
//    private boolean allToPurchase;

    /**
     * 转换成下个单子的时间
     */
    @TableField(value = "convertNextOrderTime")
    private String convertNextOrderTime;





    /**
     * 已采购品种数量
     */
//    @TableField(value = "purchaseCount")
//    private int purchaseCount;

    /**
     * 采购订单--是否都完成入库了
     */
//    @TableField(value = "allToRuku")
//    private boolean allToRuku;
//    /**
//     * 已入库品种数量
//     */
//    @TableField(value = "rukuCount")
//    private int rukuCount;

    @TableField(exist = false)
    private List<OrderItemPurchase> list_items;
    @TableField(exist = false)
    private List<OrderItemSale> list_items_sale;
    @TableField(exist = false)
    private   String purchaseState;
    @TableField(exist = false)
    private List<Goods> list_items_goods;

    //来源单据号
    @TableField(exist = false)
    private   String fromCodes;

    //配送地址
    @TableField(exist = false)
    private   String deliveryAddress;
}