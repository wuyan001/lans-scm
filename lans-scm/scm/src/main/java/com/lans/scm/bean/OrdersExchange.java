package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 销售换货单
 *
 * @TableName orders_exchange
 */
@TableName(value = "orders_exchange")
@Data
public class OrdersExchange implements Serializable {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 换货单号
     */
    @TableField(value = "code")
    private String code;

    /**
     * 销售出库单id
     */
    @TableField(value = "orderoutinvId")
    private Long orderoutinvId;

    /**
     * 销售出库单号
     */
    @TableField(value = "orderoutinvCode")
    private String orderoutinvCode;

    /**
     * 销售订单id
     */
    @TableField(value = "orderSaleId")
    private Long orderSaleId;

    /**
     * 销售订单号
     */
    @TableField(value = "orderSaleCode")
    private String orderSaleCode;

    @TableField(value = "customerId")
    private Integer customerId;

    @TableField(value = "customerName")
    private String customerName;

    @TableField(value = "linkman")
    private String linkman;

    @TableField(value = "linkphone")
    private String linkphone;

    @TableField(value = "customerAddress")
    private String customerAddress;

    /**
     * 换货数量(件数)
     */
    @TableField(value = "count")
    private BigDecimal count = BigDecimal.ZERO;

    /**
     * 新货金额合计
     */
    @TableField(value = "sum")
    private BigDecimal sum = BigDecimal.ZERO;

    /**
     * 原货金额合计
     */
    @TableField(value = "oldSum")
    private BigDecimal oldSum = BigDecimal.ZERO;

    /**
     * 换货原因
     */
    @TableField(value = "reason")
    private String reason;

    /**
     * 备注
     */
    @TableField(value = "ps")
    private String ps;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    private Date createTime;

    @TableField(value = "createBy", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    /**
     * 换货详单
     */
    @TableField(exist = false)
    private List<OrderItemExchange> list_items;

    /**
     * 原销售订单
     */
    @TableField(exist = false)
    private OrdersSale saleOrder;

    /**
     * 原销售出库单
     */
    @TableField(exist = false)
    private OrdersSaleOutinv outOrder;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
