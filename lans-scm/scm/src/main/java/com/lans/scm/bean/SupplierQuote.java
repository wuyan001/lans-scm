package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName supplier_quote
 */
@TableName(value ="supplier_quote")
@Data
public class SupplierQuote implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 供应商id
     */
    @TableField(value = "supplierid")
    private Integer supplierid;

    /**
     * 门店id（一个门店一条数据，即使价格一样也是）
     */
    @TableField(value = "mdid")
    private Long mdid;

    /**
     * 货品id
     */
    @TableField(value = "goodsid")
    private Integer goodsid;

    /**
     * 创建时间
     */
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 价格
     */
    @TableField(value = "price")
    private String price;

    /**
     * 是否是最新的价格
     */
    @TableField(value = "latest")
    private boolean latest;

    /**
     * 有效截止日期
     * 这个报价到什么时候失效
     */
    @TableField(value = "indate")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    private Date expireDate;

    /**
     * 采购是否同意这个报价
     */
    @TableField(value = "latest")
    private int state;


    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}