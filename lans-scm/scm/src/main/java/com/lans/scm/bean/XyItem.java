package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.common.XyOrderType;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName xy_item
 */
@TableName(value ="xy_item")
@Data
public class XyItem implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "goodsId")
    private Integer goodsId;

    /**
     * 
     */
    @TableField(value = "goodsName")
    private String goodsName;

    /**
     * 
     */
    @TableField(value = "goodsSpec")
    private String goodsSpec;

    /**
     * 
     */
    @TableField(value = "goodsUnit")
    private String goodsUnit;

    /**
     * 订货量
     */
    @TableField(value = "orderCount")
    private BigDecimal orderCount;

    @TableField(value = "type")
    private int type = XyOrderType.XJD;


    /**
     * 订货单的itemid
     */
    @TableField(value = "dhorderItemIds")
    private String dhorderItemIds;

    /**
     * 单据id
     */
    @TableField(value = "orderId")
    private Long orderId;

    @TableField(value = "goodsCode")
    private String goodsCode;

    /**
     * 最终确定的供应商id
     */
    @TableField(value = "supplierId")
    private Long supplierId;

    /**
     * 最终确定的供应商名称
     */
    @TableField(value = "supplierName")
    private String supplierName;

    @TableField(value = "goodsTypeName")
    private String goodsTypeName;

    @TableField(value = "goodsTypeId")
    private Integer goodsTypeId;


    @TableField(value = "templateName")
    private String templateName;

    @TableField(value = "templateId")
    private Integer templateId;

    /**
     * 最终确定的价格
     */
    @TableField(value = "goodsPrice")
    private BigDecimal goodsPrice;

    /**
     * 
     */
    @TableField(value = "ps")
    private String ps;

    /**
     * 这个商品的采购员
     */
    @TableField(value = "cgId")
    private Integer cgId;

    /**
     * 这个商品的采购员的名称
     */
    @TableField(value = "cgUserName")
    private  String cgUserName;

    @TableField(value = "pid")
    private  Long pid;

    /**
     * 发布时间----可用来做是否已发布的区分
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "bidDate")
    private Date bidDate;

    /**
     * 报价起始日期
     */
    @TableField(value = "quoteStartTime")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm",timezone = "GMT+8")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm")
    private Date quoteStartTime;

    /**
     * 报价截止日期
     */
    @TableField(value = "quoteEndTime")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm",timezone = "GMT+8")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm")
    private Date quoteEndTime;


    /**
     * 公布日期
     */
    @TableField(value = "publicTime")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm",timezone = "GMT+8")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm")
    private Date publicTime;





    /**
     * 采购发送给可以报价的供应商(报价的供应商)
     */
//    @TableField(value = "supplierIds",updateStrategy = FieldStrategy.ALWAYS)
//    private String supplierIds;
//
//    /**
//     * 可以报价的供应商的名称
//     */
//    @TableField(value = "supplierNames",updateStrategy = FieldStrategy.ALWAYS)
//    private  String supplierNames;

    @TableField(exist = false)
    private Double  tempSupplierGoodsPrice;



    @TableField(exist = false)
    List<XyItem> list_item_children;
    @TableField(exist = false)
    List<XyItemDetail> list_item_detail;


    //选择的报价在所有报价中排名第几
    @TableField(exist = false)
    private int  rank;

    @TableField(exist = false)
    private Long  tempId;

//    /**
//     * 最优的报价
//     */
//    @TableField(exist = false)
//    private  XyItemDetail optimalDetail;


    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}