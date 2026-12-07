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
 * @TableName cg_template
 */
@TableName(value ="cg_template")
@Data
public class CgTemplate implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 
     */
    @TableField(value = "updateBy",fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 
     */
    @TableField(value = "updateTime",fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    /**
     * 
     */
    @TableField(value = "ps")
    private String ps;

    /**
     *所属机构id(门店或配送中心)
     */
    @TableField(value = "deptId")
    private int deptId;

    /**
     * 给与的采购员
     */
    @TableField(value = "cgId")
    private Integer cgId;

    /**
     * 采购模板名称
     */
    @TableField(value = "name")
    private String name;

    /**
     * 采购员名称
     */
    @TableField(exist = false)
    private String cgName;

    /**
     * 详单的数量
     */
    @TableField(exist = false)
    private String count;

    @TableField(exist = false)
    private List<CgTemplateItem> list_items;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}