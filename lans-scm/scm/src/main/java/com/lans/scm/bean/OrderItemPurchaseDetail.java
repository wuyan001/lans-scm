package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.math.BigDecimal;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName order_item_purchase_detail
 */
@TableName(value ="order_item_purchase_detail")
@Data
public class OrderItemPurchaseDetail {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "itemPurchaseId")
    private Long itemPurchaseId;

    /**
     * 
     */
    @TableField(value = "mdId")
    private Integer mdId;

    /**
     * 
     */
    @TableField(value = "mdOrderCount")
    private BigDecimal mdOrderCount;

    /**
     * 
     */
    @TableField(value = "mdYsCount")
    private BigDecimal mdYsCount;

    @TableField(value = "mdYsPrice")
    private BigDecimal mdYsPrice;
    @TableField(value = "mdYsSum")
    private BigDecimal mdYsSum;


    @TableField(value = "zbSupplierId")
    private Integer zbSupplierId;

    @TableField(value = "zbSupplierName")
    private String zbSupplierName;

    @TableField(value = "ysTime")
    private String ysTime;

    /**
     * 
     */
    @TableField(value = "orderItemId")
    private Long orderItemId;

    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private Date createTime;
}
































