package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName customer_are
 */
@TableName(value ="customer_are")
@Data
public class CustomerAre {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "name")
    private String name;


    @TableField(value = "enterpriseId")
    private Integer enterpriseId;
    /**
     * 
     */
    @TableField(value = "ps")
    private String ps;

    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "updateTime",fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    /**
     * 
     */
    @TableField(value = "updateBy",fill = FieldFill.INSERT_UPDATE)
    private String updateBy;
}