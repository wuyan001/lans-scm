package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName goodstype
 */
@TableName(value ="goodstype")
@Data
public class Goodstype implements Serializable {
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 名称
     */
    @TableField(value = "name")
    private String name;

    /**
     * 具体路径
     */
    @TableField(value = "path")
    private String path="";

    /**
     * 父级id
     */
    @TableField(value = "parentId")
    private Integer parentId;

    /**
     * 删除状态：1、已删除 0、未删除
     */
    @TableField(value = "deleteStatus")
    private Integer deleteStatus;

    /** 创建时间 **/
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private Date createTime;

    /** 更新时间 **/
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "updateTime",fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;


    @TableField(value = "create_by",fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 
     */
    @TableField(value = "update_by",fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 企业id
     */
    @TableField(value = "enterpriseId")
    private int enterpriseId;

    /**
     * 类别状态（1正常 0停用）
     */
    @TableField(value = "status")
    private Integer status;


    @TableField(exist = false)
    private long  count;


    @TableField(exist = false)
    private List<Goodstype> list_sub = new ArrayList<>();

    /**
     * 后层所有goodstype的id,包含自身----移动端所用
     */
    @TableField(exist = false)
    private List<Integer> list_childrend_ids;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}