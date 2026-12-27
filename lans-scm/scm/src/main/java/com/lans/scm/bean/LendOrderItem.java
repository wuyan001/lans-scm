package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

import lombok.Data;

/**
 * 借出详单
 *
 * @TableName order_item_lend
 */
@TableName(value = "order_item_lend")
@Data
public class LendOrderItem implements Serializable {
    /**
     * 借出详单id
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 借出单id
     */
    @TableField(value = "orderId")
    private Long orderId;

    @TableField(value = "goodsId")
    private Integer goodsId;

    @TableField(value = "goodsName")
    private String goodsName;

    @TableField(value = "goodsSpec")
    private String goodsSpec;

    @TableField(value = "goodsUnit")
    private String goodsUnit;

    /**
     * 是否序列产品
     */
    @TableField(value = "sn")
    private boolean sn;

    /**
     * 单价---手动输入
     */
    @TableField(value = "price")
    private BigDecimal price;

    /**
     * 借出数量
     */
    @TableField(value = "count")
    private BigDecimal count;

    /**
     * 金额
     */
    @TableField(value = "sum")
    private BigDecimal sum;

    /**
     * 序列号id,逗号分隔
     */
    @TableField(value = "serialCodeIds")
    private String serialCodeIds;

    /**
     * 序列号,逗号分隔
     */
    @TableField(value = "serialCodes")
    private String serialCodes;

    /**
     * 借出仓库id
     */
    @TableField(value = "inventoryId")
    private Integer inventoryId;

    /**
     * 借出仓库名称
     */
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
