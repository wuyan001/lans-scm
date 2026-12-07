package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName customer_type
 */
@TableName(value ="customer_type")
@Data
public class CustomerType {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 
     */
    @TableField(value = "name")
    private String name;

    /**
     * 
     */
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    /**
     * 路径
     */
    @TableField(value = "path")
    private String path;

    /**
     * 
     */
    @TableField(value = "parentId")
    private Integer parentId;

    /**
     * 
     */
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 
     */
    @TableField(value = "createBy",fill = FieldFill.INSERT)
    private String createBy;
}