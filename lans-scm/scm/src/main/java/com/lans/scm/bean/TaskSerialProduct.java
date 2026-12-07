package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName task_serial_product
 */
@TableName(value ="task_serial_product")
@Data
public class TaskSerialProduct {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "taskId")
    private Long taskId;

    /**
     * 
     */
    @TableField(value = "taskRkId")
    private Long taskRkId;

    /**
     * 
     */
    @TableField(value = "goodsId")
    private Long goodsId;

    @TableField(value = "orderItemSaleIds")
    private String orderItemSaleIds;

    @TableField(value = "orderSaleIds")
    private String orderSaleIds;



    /**
     * 
     */
    @TableField(value = "goodsName")
    private String goodsName;

    /**
     * 
     */
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 
     */
    @TableField(value = "serialCode")
    private String serialCode;

    /**
     * 
     */
//    @TableField(value = "enterpriseId",fill = FieldFill.INSERT)
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    /**
     * 默认可用
     */
    @TableField(value = "canuse")
    private boolean canuse = true;

    /**
     * 
     */
    @TableField(value = "inventoryId")
    private Integer inventoryId;

    /**
     * 
     */
    @TableField(value = "inventoryName")
    private String inventoryName;

    /**
     * 批次号--生产入库单号
     */
    @TableField(value = "rkCode")
    private String rkCode;

    /**
     * 
     */
    @TableField(value = "ptId")
    private Long ptId;

    /**
     * 序列产品---使用掉的类型
     * 会有很多种可能---随着时间的推移---会有多种可能---都需要进行记录
     * 格式以,区分
     */
    @TableField(value = "outType")
    private String outType;

    /**
     * 
     */
    @TableField(value = "ptmId")
    private Long ptmId;

    @TableField(exist = false)
    private boolean yudingCode;
}