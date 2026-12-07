package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName pretaskitem
 */
@TableName(value ="pretaskitem")
@Data
public class Pretaskitem {
    /**
     *
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField(value = "createTime", fill = FieldFill.INSERT)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @TableField(value = "createBy", fill = FieldFill.INSERT)
    private String createBy;

    /**
     *
     */
    @TableField(value = "ptId")
    private Long ptId;

    /**
     *
     */
    @TableField(value = "ptmId")
    private Long ptmId;

    /**
     *
     */
    @TableField(value = "code")
    private String code;

    /**
     *
     */
    @TableField(value = "plainTime")
    private String plainTime;

    /**
     *
     */
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    /**
     *
     */
    @TableField(value = "ps")
    private String ps;
}