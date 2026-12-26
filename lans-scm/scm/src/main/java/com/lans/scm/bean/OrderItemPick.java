package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 领料单详单
 *
 * @TableName order_item_pick
 */
@TableName(value = "order_item_pick")
@Data
public class OrderItemPick implements Serializable {
    /**
     * 领料详单id
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 领料单id
     */
    @TableField(value = "orderId")
    private Long orderId;

    /**
     * 货品id
     */
    @TableField(value = "goodsId")
    private Integer goodsId;

    /**
     * 货品名称
     */
    @TableField(value = "goodsName")
    private String goodsName;

    /**
     * 货品规格
     */
    @TableField(value = "goodsSpec")
    private String goodsSpec;

    /**
     * 货品编码
     */
    @TableField(value = "goodsCode")
    private String goodsCode;

    /**
     * 订货单位
     */
    @TableField(value = "unit")
    private String unit;
    
    /**
     * 申请数量
     */
    @TableField(value = "orderCount")
    private String orderCount;

    /**
     * 实收数量
     */
    @TableField(value = "actualCount")
    private String actualCount;

    /**
     * 累计退料数量
     */
    @TableField(value = "returnCount")
    private String returnCount;

    /**
     * 门店id
     */
    @TableField(value = "mdId")
    private Integer mdId;

    /**
     * 企业id
     */
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    /**
     * 更新时间
     */
    @TableField(value = "updateTime")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    /**
     * 门店仓库中的库存
     */
    @TableField(exist = false)
    private InventoryItems inventoryItems;

    /**
     * 当前的库存数量
     */
    @TableField(exist = false)
    private String storeCount;

    /**
     * 当前可退料数量
     */
    @TableField(exist = false)
    private String canReturnCount;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
