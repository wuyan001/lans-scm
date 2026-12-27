package com.lans.scm.bean;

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
import java.util.List;

/**
 * 付款集合单
 *
 * @TableName orders_payment_coll
 */
@TableName(value = "orders_payment_coll")
@Data
public class OrdersPaymentColl implements Serializable {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 付款集合单号
     */
    @TableField(value = "code")
    private String code;

    /**
     * 创建时间
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "createTime", fill = com.baomidou.mybatisplus.annotation.FieldFill.INSERT)
    private Date createTime;

    @TableField(value = "createBy", fill = com.baomidou.mybatisplus.annotation.FieldFill.INSERT)
    private String createBy;

    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    @TableField(value = "supplierId")
    private Integer supplierId;

    @TableField(value = "supplierName")
    private String supplierName;

    /**
     * 包含的采购验收单id(逗号分隔)
     */
    @TableField(value = "orderPurchaseYsIds")
    private String orderPurchaseYsIds;

    /**
     * 包含的采购订单id(逗号分隔)
     */
    @TableField(value = "orderPurchaseIds")
    private String orderPurchaseIds;

    /**
     * 验收单数量
     */
    @TableField(value = "ysOrderCount")
    private int ysOrderCount;

    /**
     * 品种数
     */
    @TableField(value = "count")
    private int count;

    /**
     * 单据金额合计
     */
    @TableField(value = "sum")
    private BigDecimal sum;

    /**
     * 付款金额合计
     */
    @TableField(value = "paySum")
    private BigDecimal paySum;

    /**
     * 付款时间
     */
    @TableField(value = "payTime")
    private String payTime;

    /**
     * 备注
     */
    @TableField(value = "ps")
    private String ps;

    /**
     * 付款单列表(每个验收单一条,展示用)
     */
    @TableField(exist = false)
    private List<OrdersPayment> list_payments;

    /**
     * 付款明细(展示用,验收明细快照)
     */
    @TableField(exist = false)
    private List<OrderItemPayment> list_items;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
