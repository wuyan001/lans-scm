package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 付款详单
 *
 * @TableName order_item_payment
 */
@TableName(value = "order_item_payment")
@Data
public class OrderItemPayment implements Serializable {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 付款单id
     */
    @TableField(value = "orderId")
    private Long orderId;

    /**
     * 付款集合单id
     */
    @TableField(value = "collId")
    private Long collId;

    /**
     * 采购验收单id
     */
    @TableField(value = "orderPurchaseYsId")
    private Long orderPurchaseYsId;

    /**
     * 采购订单id
     */
    @TableField(value = "orderPurchaseId")
    private Long orderPurchaseId;

    /**
     * 采购验收详单id
     */
    @TableField(value = "ysItemId")
    private Long ysItemId;

    /**
     * 来源验收单号
     */
    @TableField(value = "ysCode")
    private String ysCode;

    @TableField(value = "goodsId")
    private Integer goodsId;

    @TableField(value = "goodsName")
    private String goodsName;

    @TableField(value = "spec")
    private String spec;

    @TableField(value = "unit")
    private String unit;

    /**
     * 验收数量
     */
    @TableField(value = "ysCount")
    private BigDecimal ysCount;

    /**
     * 验收价格
     */
    @TableField(value = "ysPrice")
    private BigDecimal ysPrice;

    /**
     * 验收金额
     */
    @TableField(value = "ysSum")
    private BigDecimal ysSum;

    @TableField(value = "supplierId")
    private Integer supplierId;

    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
