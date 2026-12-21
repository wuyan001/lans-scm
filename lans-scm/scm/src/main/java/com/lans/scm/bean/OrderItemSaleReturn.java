package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

import lombok.Data;

/**
 * 销售退货详单
 *
 * @TableName order_item_sale_return
 */
@TableName(value = "order_item_sale_return")
@Data
public class OrderItemSaleReturn implements Serializable {
    /**
     *
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 退货单id
     */
    @TableField(value = "orderId")
    private Long orderId;

    /**
     * 原销售订单id
     */
    @TableField(value = "saleOrderId")
    private Long saleOrderId;

    /**
     * 原销售明细id
     */
    @TableField(value = "saleItemId")
    private Long saleItemId;

    /**
     * 原销售出库单详单id(从销售出库单退货时记录)
     */
    @TableField(value = "saleOutItemId")
    private Long saleOutItemId;

    @TableField(value = "goodsId")
    private Integer goodsId;

    @TableField(value = "goodsName")
    private String goodsName;

    @TableField(value = "goodsSpec")
    private String goodsSpec;

    @TableField(value = "goodsUnit")
    private String goodsUnit;

    /**
     * 1:销售品,2:配件,3:半成品,4:赠品,5:其他
     */
    @TableField(value = "saleType")
    private Integer saleType;

    /**
     * 单价
     */
    @TableField(value = "price")
    private BigDecimal price;

    /**
     * 退货数量
     */
    @TableField(value = "count")
    private BigDecimal count;

    /**
     * 退货金额
     */
    @TableField(value = "sum")
    private BigDecimal sum;

    /**
     * 备注
     */
    @TableField(value = "ps")
    private String ps;

    /**
     * 是否有序列号
     */
    @TableField(value = "sn")
    private boolean sn;

    /**
     * 序列号id
     */
    @TableField(value = "serialCodeIds")
    private String serialCodeIds;

    /**
     * 序列号
     */
    @TableField(value = "serialCodes")
    private String serialCodes;

    @TableField(value = "inventoryId")
    private Integer inventoryId;

    @TableField(value = "inventoryName")
    private String inventoryName;

    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    /**
     * 提交时携带的序列号id
     */
    @TableField(exist = false)
    private List<Long> list_serial_product_ids;

    /**
     * 序列号信息
     */
    @TableField(exist = false)
    private List<TaskSerialProduct> list_serial_products;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
