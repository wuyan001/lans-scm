package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName xy_item_detail
 */
@TableName(value ="xy_item_detail")
@Data
public class XyItemDetail implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 询价详单中对应的Id
     */
    @TableField(value = "itemId")
    private Long itemId;



    /**
     * 当前报价的供应商
     */
    @TableField(value = "supplierId")
    private Integer supplierId;

    @TableField(value = "supplierName")
    private String supplierName;

    /**
     * 报价时间
     */
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;


    /**
     * 商品id
     */
    @TableField(value = "goodsId")
    private Integer goodsId;
    @TableField(value = "goodsName")
    private String goodsName;
    /**
     * 对商品的报价
     */
    @TableField(value = "goodsPrice")
    private BigDecimal goodsPrice;
    @TableField(value = "goodsSpec")
    private String goodsSpec;
    @TableField(value = "goodsUnit")
    private String goodsUnit;

    /**
     * 对商品的报价
     */
    @TableField(value = "orderCount")
    private BigDecimal orderCount;
    /**
     * 
     */
    @TableField(value = "ps")
    private String ps;

    /**
     * 发起方
     * 0:甲方发的,1:供应商发的
     */
    @TableField(value = "initiator ")
    private int initiator ;

    @TableField(value = "createBy",fill = FieldFill.INSERT)
    private String createBy;


    //他的报价在所有报价中排名第几
    @TableField(exist = false)
    private int rank;



    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}