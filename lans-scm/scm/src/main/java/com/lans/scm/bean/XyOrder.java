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
 * @TableName xy_order
 */
@TableName(value ="xy_order")
@Data
public class XyOrder implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 更新者
     */
    @TableField(value = "updateBy",fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 创建日期
     */
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm",timezone = "GMT+8")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm")
    private Date createTime;

    /**
     * 公布日期
     */
    @TableField(value = "publicTime")
    @JsonFormat(pattern = "yyyy-MM-dd",timezone = "GMT+8")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date publicTime;

    /**
     * 是否全部报价
     */
    @TableField(value = "allQuote")
    private boolean allQuote;

    @TableField(value = "pushdownTime")
    private String pushdownTime;

    /**
     * 是否密封报价
     */
    @TableField(value = "sealQuote")
    private boolean sealQuote;


    /**
     * 询价单上中标orderId
     */
    @TableField(value = "zbOrderId")
    private Long zbOrderId;

    /**
     * 询价单上中标orderId
     */
    @TableField(value = "zbSupplierIds")
    private String zbSupplierIds;
    /**
     * 中标时间--原始单使用
     */
    @TableField(value = "zbTime")
    private String zbTime;


    /**
     * 报价起始日期
     */
    @TableField(value = "quoteStartTime")
    @JsonFormat(pattern = "yyyy-MM-dd",timezone = "GMT+8")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date quoteStartTime;

    /**
     * 报价截止日期
     */
    @TableField(value = "quoteEndTime")
    @JsonFormat(pattern = "yyyy-MM-dd",timezone = "GMT+8")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date quoteEndTime;

    /**
     * 报的价格的失效日期
     */
    @TableField(value = "loseTime")
    @JsonFormat(pattern = "yyyy-MM-dd",timezone = "GMT+8")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date loseTime;

    /**
     * 中标结果发布时间
     */
    @TableField(value = "bidDate")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm",timezone = "GMT+8")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm")
    private Date bidDate;

    /**
     * 详单数量
     */
    @TableField(value = "count")
    private Integer count;

    /**
     * 用户id
     */
    @TableField(value = "uid")
    private Integer uid;

    /**
     * 企业id
     */
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;


    @TableField(value = "supplierId")
    private Long supplierId;
    @TableField(value = "supplierName")
    private String supplierName;
    @TableField(value = "pid")
    private Long pid;
    @TableField(value = "ps")
    private String ps;
    /**
     * 是否是整单中标
     */
    @TableField(value = "orderBid")
    private boolean orderBid;

    /**
     * 发布报价的机构(配送中心/门店)
     */
    @TableField(value = "deptId")
    private Integer deptId;

    /**
     * 单据编码
     */
    @TableField(value = "code")
    private String code;



    /**
     * 发布方式(1:发布给供应商,2:发布给采购员,3:需审核)
     */
//    @TableField(value = "publishType")
//    private int publishType=1;

    /**
     * 单据的标题
     */
    @TableField(value = "title")
    private String title;

    @TableField(value = "orderMoney")
    private BigDecimal orderMoney;
    @TableField(value = "priceMoney")
    private BigDecimal priceMoney;
    @TableField(value = "quoteCount")
    private int quoteCount;
    @TableField(value = "quoteTime")
    private String quoteTime;
    @TableField(value = "supplierIds")
    private String supplierIds;

    @TableField(value = "type")
    private int type = XyOrderType.XJD;


    /**
     * 状态:
     * 1:未发布,2:报价中,3:报价截止,4:已公布
     */
    @TableField(exist = false)
    private Integer state;

    /**
     * 报价数量
     */
    @TableField(exist = false)
    private long count_quote;

    @TableField(exist = false)
    private List<XyItem> list_items;

    /**
     * 有多少个商品已经报价
     */
    @TableField(exist = false)
    private long quoteGoodsCount;

    @TableField(exist = false)
    private  List<XyOrder> list_children;


    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}