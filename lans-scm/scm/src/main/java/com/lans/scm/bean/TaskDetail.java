package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName task_detail
 */
@TableName(value ="task_detail")
@Data
public class TaskDetail {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "startTime")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    /**
     * 
     */
    @TableField(value = "endTime")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    /**
     * 
     */
    @TableField(value = "tid")
    private Long tid;

    /**
     * 报工数量
     */
    @TableField(value = "count")
    private BigDecimal count;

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
     * 用时
     */
    @TableField(value = "workHour")
    private BigDecimal workHour;

    @TableField(value = "uid")
    private Integer uid;

    @TableField(value = "uName")
    private String uName;

    /**
     * 
     */
    @TableField(value = "ps")
    private String ps;

    /**
     * 
     */
    @TableField(value = "status")
    private Integer status;

    @TableField(exist = false)
    private String status_str;

    @TableField(exist = false)
    private String ps_color;
}