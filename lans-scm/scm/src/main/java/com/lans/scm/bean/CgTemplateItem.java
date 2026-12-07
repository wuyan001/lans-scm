package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Data;

/**
 * 
 * @TableName cg_template_goods
 */
@TableName(value ="cg_template_item")
@Data
public class CgTemplateItem implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 采购员Id(用户Id)
     */
    @TableField(value = "cgId")
    private Integer cgId;

    /**
     * 
     */
    @TableField(value = "goodsId")
    private Integer goodsId;

    /**
     *机构id(门店/配送中心)
     */
    @TableField(value = "deptId")
    private Integer deptId;

    /**
     * 模板id
     */
    @TableField(value = "templateId")
    private Integer templateId;


    @TableField(exist = false)
    private String templateName;

    @TableField(exist = false)
    private String goodsName;
    @TableField(exist = false)
    private String goodsSpec;
    @TableField(exist = false)
    private String goodsTypeName;
    @TableField(exist = false)
    private Integer goodsTypeId;
    @TableField(exist = false)
    private String goodsUnit;
    @TableField(exist = false)
    private String cgName;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}