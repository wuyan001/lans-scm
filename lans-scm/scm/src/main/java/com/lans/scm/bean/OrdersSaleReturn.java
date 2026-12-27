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
 * 销售退货单
 *
 * @TableName orders_sale_return
 */
@TableName(value = "orders_sale_return")
@Data
public class OrdersSaleReturn implements Serializable {
    /**
     *
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 退货单号
     */
    @TableField(value = "code")
    private String code;

    /**
     * 原销售订单id
     */
    @TableField(value = "orderSaleId")
    private Long orderSaleId;

    /**
     * 原销售订单号
     */
    @TableField(value = "orderSaleCode")
    private String orderSaleCode;

    /**
     * 原销售出库单id(从销售出库单退货时记录)
     */
    @TableField(value = "orderoutinvId")
    private Long orderoutinvId;

    @TableField(value = "customerId")
    private Integer customerId;

    /**
     * 门店,客户
     */
    @TableField(value = "customerName")
    private String customerName;

    @TableField(value = "linkman")
    private String linkman;

    /**
     * 联系电话
     */
    @TableField(value = "linkphone")
    private String linkphone;

    @TableField(value = "customerAddress")
    private String customerAddress;

    /**
     * 入库仓库id
     */
    @TableField(value = "inventoryId")
    private Integer inventoryId;

    /**
     * 入库仓库名称
     */
    @TableField(value = "inventoryName")
    private String inventoryName;

    /**
     * 退货原因
     */
    @TableField(value = "reason")
    private String reason;

    /**
     * 退货数量合计(产成品---与销售订单count口径一致)
     */
    @TableField(value = "count")
    private BigDecimal count;

    /**
     * 退货数量合计(全部明细)
     */
    @TableField(value = "totalCount")
    private BigDecimal totalCount = BigDecimal.ZERO;

    /**
     * 退货金额
     */
    @TableField(value = "sum")
    private BigDecimal sum;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    private Date createTime;

    @TableField(value = "createBy", fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 企业id
     */
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    /**
     * 退货详单
     */
    @TableField(exist = false)
    private List<OrderItemSaleReturn> list_items;

    /**
     * 原销售订单
     */
    @TableField(exist = false)
    private OrdersSale saleOrder;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
