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
 * 付款单(采购验收单本次付款,通过collId关联付款集合单)
 *
 * @TableName orders_payment
 */
@TableName(value = "orders_payment")
@Data
public class OrdersPayment implements Serializable {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 所属付款集合单id
     */
    @TableField(value = "collId")
    private Long collId;

    /**
     * 付款单号
     */
    @TableField(value = "code")
    private String code;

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
     * 验收单号
     */
    @TableField(value = "ysCode")
    private String ysCode;

    /**
     * 验收单单据金额
     */
    @TableField(value = "ysSum")
    private BigDecimal ysSum;

    /**
     * 本次付款金额
     */
    @TableField(value = "paySum")
    private BigDecimal paySum;

    /**
     * 本次付款是否完成该验收单付款(checkbox):0否,1是
     */
    @TableField(value = "isFinish")
    private int isFinish;

    /**
     * 付款备注
     */
    @TableField(value = "ps")
    private String ps;

    /**
     * 付款时间
     */
    @TableField(value = "payTime")
    private String payTime;

    /**
     * 付款明细(展示用,验收明细快照)
     */
    @TableField(exist = false)
    private List<OrderItemPayment> list_items;

    /**
     * 提交的验收单付款行(创建付款单页面提交用)
     */
    @TableField(exist = false)
    private List<OrdersPayment> list_ys;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
