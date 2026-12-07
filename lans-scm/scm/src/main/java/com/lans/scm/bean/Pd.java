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
 * @TableName pd
 */
@TableName(value ="pd")
@Data
public class Pd implements Serializable {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 创建时间
     */
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 创建人
     */
    @TableField(value = "createBy")
    private String createBy;
    /**
     * 单据编号
     */
    @TableField(value = "code")
    private String code;

    /**
     * 单据编号
     */
    @TableField(value = "tag")
    private String tag;


    /**
     * 盘点条目数量
     */
    @TableField(value = "count")
    private Integer count;


    /**
     * 仓库名称
     */
    @TableField(value = "inventoryName")
    private String inventoryName;



    /**
     * 仓库id
     */
    @TableField(value = "inventoryId")
    private Integer inventoryId;


    /**
     * 已盘点的数量---动态的
     */
    @TableField(exist = false)
    private int countPd;

    /**
     * 盘点人
     */
    @TableField(exist = false)
    private String pdUname;

    /**
     * 盘点人id
     */
    @TableField(exist = false)
    private int pdUid;



    @TableField(exist = false)
    private List<PdItem> list_items;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}