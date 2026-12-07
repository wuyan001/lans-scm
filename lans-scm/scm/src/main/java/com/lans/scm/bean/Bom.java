package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName bom
 */
@TableName(value ="bom")
@Data
public class Bom {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;



    /**
     * 
     */
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @TableField(value = "updateTime", fill = FieldFill.INSERT_UPDATE)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    /**
     * 
     */
    @TableField(value = "goodsId")
    private Long goodsId;

    /**
     * 
     */
    @TableField(value = "active")
    private Integer active;

    /**
     * 
     */
    @TableField(value = "description")
    private String description;

    /**
     * 
     */
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    @TableField(exist = false)
    private List<BomItem> list_items;
}