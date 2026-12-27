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
 * 销售换货详单
 *
 * @TableName order_item_exchange
 */
@TableName(value = "order_item_exchange")
@Data
public class OrderItemExchange implements Serializable {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 换货单id
     */
    @TableField(value = "orderId")
    private Long orderId;

    /**
     * 销售出库单id
     */
    @TableField(value = "orderoutinvId")
    private Long orderoutinvId;

    /**
     * 原销售出库详单id
     */
    @TableField(value = "saleOutItemId")
    private Long saleOutItemId;

    /**
     * 销售订单id
     */
    @TableField(value = "orderSaleId")
    private Long orderSaleId;

    /**
     * 原销售详单id
     */
    @TableField(value = "saleItemId")
    private Long saleItemId;

    /**
     * 替换后出库详单id
     */
    @TableField(value = "newSaleOutItemId")
    private Long newSaleOutItemId;

    /**
     * 替换后销售详单id
     */
    @TableField(value = "newSaleItemId")
    private Long newSaleItemId;

    /**
     * 新货-货品id
     */
    @TableField(value = "goodsId")
    private Integer goodsId;

    @TableField(value = "goodsName")
    private String goodsName;

    @TableField(value = "goodsSpec")
    private String goodsSpec;

    @TableField(value = "goodsUnit")
    private String goodsUnit;

    @TableField(value = "saleType")
    private Integer saleType;

    @TableField(value = "sn")
    private boolean sn = true;

    /**
     * 新货单价
     */
    @TableField(value = "price")
    private BigDecimal price;

    /**
     * 换货数量(固定1)
     */
    @TableField(value = "count")
    private BigDecimal count = BigDecimal.ONE;

    /**
     * 新货金额
     */
    @TableField(value = "sum")
    private BigDecimal sum;

    /**
     * 新序列号id
     */
    @TableField(value = "serialCodeId")
    private Long serialCodeId;

    /**
     * 新序列号
     */
    @TableField(value = "serialCode")
    private String serialCode;

    /**
     * 新货出库仓库id
     */
    @TableField(value = "inventoryId")
    private Integer inventoryId;

    @TableField(value = "inventoryName")
    private String inventoryName;

    /**
     * 原货-货品id
     */
    @TableField(value = "oldGoodsId")
    private Integer oldGoodsId;

    @TableField(value = "oldGoodsName")
    private String oldGoodsName;

    @TableField(value = "oldGoodsSpec")
    private String oldGoodsSpec;

    @TableField(value = "oldGoodsUnit")
    private String oldGoodsUnit;

    @TableField(value = "oldSaleType")
    private Integer oldSaleType;

    @TableField(value = "oldSn")
    private boolean oldSn = true;

    /**
     * 原货单价
     */
    @TableField(value = "oldPrice")
    private BigDecimal oldPrice;

    /**
     * 原货金额
     */
    @TableField(value = "oldSum")
    private BigDecimal oldSum;

    /**
     * 原序列号id
     */
    @TableField(value = "oldSerialCodeId")
    private Long oldSerialCodeId;

    /**
     * 原序列号
     */
    @TableField(value = "oldSerialCode")
    private String oldSerialCode;

    /**
     * 原货退回仓库id
     */
    @TableField(value = "oldInventoryId")
    private Integer oldInventoryId;

    @TableField(value = "oldInventoryName")
    private String oldInventoryName;

    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    private Date createTime;

    @TableField(exist = false)
    private List<TaskSerialProduct> list_old_serials;

    @TableField(exist = false)
    private List<TaskSerialProduct> list_new_serials;

    /**
     * 换货单号(详情/历史展示用)
     */
    @TableField(exist = false)
    private String exchangeCode;

    /**
     * 换货原因(详情/历史展示用)
     */
    @TableField(exist = false)
    private String reason;

    /**
     * 换货时间(详情/历史展示用)
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(exist = false)
    private Date exchangeTime;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
