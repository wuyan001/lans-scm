package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName orders_sale_outinv
 */
@TableName(value ="orders_sale_outinv")
@Data
public class OrdersSaleOutinv {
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

//    @TableField(value = "orderSaleIds")
//    private String orderSaleIds;
//
//    @TableField(value = "orderSaleCodes")
//    private String orderSaleCodes;


    @TableField(value = "orderSaleId")
    private Long orderSaleId;

    @TableField(value = "orderSaleCode")
    private String orderSaleCode;




    @TableField(value = "customerId")
    private Integer customerId;
    @TableField(value = "customerName")
    private String customerName;


    @TableField(value = "settleCustomerId")
    private Integer settleCustomerId;
    @TableField(value = "settleCustomerName")
    private String settleCustomerName;


    /**
     * 
     */
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private Date createTime;
    /**
     * 交货日期
     */
//    @DateTimeFormat(pattern="yyyy-MM-dd")
//    @JsonFormat(pattern="yyyy-MM-dd",timezone = "GMT+8")
//    @TableField(value = "deliveryDate")
//    private Date deliveryDate;


    @TableField(value = "dbilldate")
    @DateTimeFormat(pattern="yyyy-MM-dd")
    @JsonFormat(pattern="yyyy-MM-dd",timezone = "GMT+8")
    private Date dbilldate;


    /**
     * 
     */
    @TableField(value = "createBy",fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 
     */
//    @TableField(value = "inventoryName")
//    private String inventoryName;
//    @TableField(value = "inventoryId")
//    private Integer inventoryId;

    /**
     * 出库单名称
     */
    @TableField(value = "name")
    private String name;

    @TableField(value = "mdId")
    private Integer mdId;

    /**
     * 销售品的数量
     */
    @TableField(value = "count")
    private BigDecimal count;


    /**
     * 销售品的数量+配件的数量
     */
    @TableField(value = "countTotal")
    private Long countTotal;

    /**
     * 退货数量(累计,产成品口径)
     */
    @TableField(value = "returnCount")
    private BigDecimal returnCount = BigDecimal.ZERO;


    /**
     * 出库人名称
     */
//    @TableField(value = "operatorName")
//    private String operatorName;
//
//    /**
//     * 出库人id
//     */
//    @TableField(value = "operatorUid")
//    private Integer operatorUid;
//
//    /**
//     * 出库人联系方式
//     */
//    @TableField(value = "operatorPhone")
//    private String operatorPhone;

    /**
     * 关联的销售单ids
     */
//    @TableField(value = "orderSaleIds")
//    private String orderSaleIds;

    @TableField(value = "sum")
    private BigDecimal sum;
    /**
     * 
     */
//    @TableField(value = "enterpriseId",fill = FieldFill.INSERT)
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;


    @TableField(exist = false)
    private List<OrderItemSaleOut> list_items;

    @TableField(exist = false)
    private List<OrderItemSale> list_items_sale;
}