package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.util.List;

import lombok.Data;

/**
 * 
 * @TableName task_ll_ck_item
 */
@TableName(value ="task_ll_ck_item")
@Data
public class TaskLlCkItem {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 
     */
    @TableField(value = "count")
    private BigDecimal count;

    /**
     * 
     */
    @TableField(value = "goodsId")
    private Integer goodsId;

    /**
     * 对应领料详单的id
     */
    @TableField(value = "llitemId")
    private Long llitemId;



    /**
     * 
     */
    @TableField(value = "goodsName")
    private String goodsName;

    /**
     * 
     */
    @TableField(value = "goodsSpec")
    private String goodsSpec;

    /**
     * 
     */
    @TableField(value = "goodsUnit")
    private String goodsUnit;

    /**
     * 
     */
//    @TableField(value = "goodsPrice")
//    private String goodsPrice;

    /**
     * 
     */
    @TableField(value = "inventoryName")
    private String inventoryName;

    /**
     * 
     */
    @TableField(value = "inventoryId")
    private Integer inventoryId;

    /**
     * 
     */
    @TableField(value = "inventoryItemId")
    private Integer inventoryItemId;

    /**
     * 
     */
    @TableField(value = "orderId")
    private Long orderId;

    @TableField(value = "ptmId")
    private Long ptmId;

    @TableField(value = "ptId")
    private Long ptId;

    @TableField(value = "tid")
    private Long tid;

    @TableField(value = "serialCodeIds")
    private String serialCodeIds;
}