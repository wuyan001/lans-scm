package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName order_item_del
 */
@TableName(value ="order_item_del")
@Data
public class OrderItemDel implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 
     */
    @TableField(value = "orderItemId")
    private Long orderItemId;

    /**
     * 派送数量
     */
    @TableField(value = "psCount")
    private String psCount;

    /**
     * 派送单的id
     */
    @TableField(value = "pid")
    private Integer pid;

    /**
     * 
     */
    @TableField(value = "uid")
    private Integer uid;

    /**
     * 
     */
    @TableField(value = "uname")
    private String uname;

    /**
     * 
     */
    @TableField(value = "updateTime",fill = FieldFill.INSERT_UPDATE)
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    private Date updateTime;

    /**
     * 为查流水做标记
     */
    @TableField(value = "goodsId")
    private Integer goodsId;

    /**
     * 派送价格---订货价格
     */
    @TableField(value = "psPrice")
    private String psPrice;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}