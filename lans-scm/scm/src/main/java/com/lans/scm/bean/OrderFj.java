package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName ordersfj
 */
@TableName(value ="ordersfj")
@Data
public class OrderFj implements Serializable {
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

    @TableField(value = "deptId")
    private int deptId;


    @TableField(value = "plainTime")
    private String plainTime;

    @TableField(value = "code")
    private String code;

    /**
     * 
     */
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    private Date createTime;

    /**
     * 
     */
    @TableField(value = "updateTime",fill = FieldFill.INSERT_UPDATE)
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    private Date updateTime;



    @TableField(exist = false)
    private List<OrderItem> list_items;

    @TableField(exist = false)
    private String mdCount;

    @TableField(exist = false)
    private String count;

    /**
     * 已提交进度--绑定进度
     */
    @TableField(exist = false)
    private String bindCount;


    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}