package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 
 * @TableName sale_mrp_item
 */
@TableName(value ="sale_mrp_item")
@Data
public class SaleMrpItem {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "saleItemIds")
    private String saleItemIds;

//    @TableField(value = "yhItemIds")
//    private String yhItemIds;

    /**
     * 
     */
    @TableField(value = "lyCount")
    private BigDecimal lyCount;

    @TableField(value = "goodsId")
    private Integer goodsId;

    /**
     * 
     */
    @TableField(value = "purchaseCount")
    private BigDecimal purchaseCount;

    /**
     * 
     */
    @TableField(value = "processCount")
    private BigDecimal processCount;

    /**
     * 库存可用量
     */
    @TableField(value = "inventoryAvailableCount")
    private BigDecimal inventoryAvailableCount;

    /**
     * 需求量
     */
    @TableField(value = "requireCount")
    private BigDecimal requireCount;

    /**
     * 已出库量
     */
    @TableField(value = "outInvCount")
    private BigDecimal outInvCount;

    /**
     * 
     */
    @TableField(value = "orderId")
    private Long orderId;
}