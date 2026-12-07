package com.lans.scm.bean;

import cn.hutool.log.Log;
import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 派送单
 */
@TableName(value ="ordersdel")
@Data
public class OrderDel implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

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
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    private java.util.Date createTime;

    /**
     * 关联验收单id
     */
    @TableField(value = "orderId")
    private long orderId;

    /**
     * 
     */
    @TableField(value = "count")
    private String count;

    /**
     * 
     */
    @TableField(value = "plainTime")
    private Date plainTime;

    /**
     * 
     */
    @TableField(value = "deptId")
    private Integer deptId;

    /**
     * 
     */
    @TableField(value = "code")
    private String code;

    /**
     * 
     */
    @TableField(value = "flag")
    private String flag;


    @TableField(exist = false)
    private List<OrderItemDel> list_items;


    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}