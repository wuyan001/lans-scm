package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName order_item_fj
 */
@TableName(value ="order_item_fj")
@Data
public class OrderItemFj implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 
     */
    @TableField(value = "orderItemId")
    private long orderItemId;

    /**
     * 
     */
    @TableField(value = "uid")
    private Integer uid;

    /**
     * 分拣人
     */
    @TableField(value = "uname")
    private String uname;

    /**
     * 分拣数量
     */
    @TableField(value = "fjCount")
    private String fjCount;

    @TableField(value = "plainTime")
    private String plainTime;

    @TableField(value = "pid")
    private int pid;

    /**
     * 更新时间
     */
    @TableField(value = "updateTime", fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}