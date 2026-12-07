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
 * @TableName role
 */
@TableName(value ="role")
@Data
public class Role implements Serializable {

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 角色名称
     */
    @TableField(value = "name")
    private String name;

    /**
     * 角色标签
     */
    @TableField(value = "tag")
    private String tag;

    /**
     * 描述
     */
    @TableField(value = "remark")
    private String remark;

    /**
     * 1:可编辑;0:不可编辑
     */
    @TableField(value = "editable")
    private Integer editable;

    /**
     * 创建时间
     */
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 更新时间
     */
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "updateTime",fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    /**
     * 创建者
     */
    @TableField(value = "create_by",fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 更新者
     */
    @TableField(value = "update_by",fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 删除状态：1、已删除 0、未删除
     */
    @TableField(value = "deleteStatus")
    private Integer deleteStatus;

    @TableField(value = "cateId")
    private Integer cateId;

    @TableField(value = "deptTypes")
    private String deptTypes;

    @TableField(exist = false)
    private String deptTypeTag;

    @TableField(exist = false)
    private String cateName;

    @TableField(exist = false)
    private List<Integer> deptTypes_int;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}