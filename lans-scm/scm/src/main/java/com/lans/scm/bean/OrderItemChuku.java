package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName order_item_chuku
 */
@TableName(value ="order_item_chuku")
@Data
public class OrderItemChuku implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "orderItemId")
    private Long orderItemId;

    /**
     * 出库数量
     */
    @TableField(value = "count")
    private String count;


    /**
     * 计划入出库数量
     */
    @TableField(value = "plainCount")
    private String plainCount;

    /**
     * 出库单的id
     */
    @TableField(value = "orderId")
    private Long orderId;



//    @TableField(value = "flag")
//    private String flag;




    /**
     * 为查流水做标记
     */
    @TableField(value = "goodsId")
    private Integer goodsId;

    /**
     * 仓库名称
     */
    @TableField(value = "inventoryName")
    private String inventoryName;

    /**
     * 仓库id
     */
    @TableField(value = "inventoryId")
    private Integer inventoryId;

    @TableField(value = "goodsName")
    private String goodsName;

    @TableField(value = "goodsSpec")
    private String goodsSpec;

    @TableField(value = "goodsUnit")
    private String goodsUnit;

    @TableField(value = "goodsPrice")
    private String goodsPrice;


    /**
     * 出库后数量
     */
//    @TableField(value = "tempStoreCount")
//    private String tempStoreCount;

    @TableField(exist = false)
    private OrderItem orderItem;

    /**
     * 领料详单---type=PICK 时使用
     */
    @TableField(exist = false)
    private OrderItemPick pickItem;





    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}