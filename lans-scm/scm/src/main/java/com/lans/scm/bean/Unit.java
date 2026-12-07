package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName unit
 */
@TableName(value ="unit")
@Data
public class Unit implements Serializable {
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;
    /**
     * 名称
     */
    @TableField(value = "name")
    private String name;

    /**
     * 企业Id
     */
    @TableField(value = "enterpriseId")
    private int enterpriseId;
    /**
     * 维度id
     */
    @TableField(value = "parentId")
    private Integer parentId;
    /**
     * 删除状态：1、已删除 0、未删除
     */
    @TableField(value = "deleteStatus")
    private Integer deleteStatus;

    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private Date createTime;

    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "updateTime",fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    @TableField(value = "create_by",fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "update_by",fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 是否可编辑
     */
    @TableField(value = "editable")
    private boolean editable;
 
    //维度
    @TableField(exist = false)
    private String wd;


    @TableField(exist = false)
    private BigDecimal ratio = BigDecimal.ONE;


    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}