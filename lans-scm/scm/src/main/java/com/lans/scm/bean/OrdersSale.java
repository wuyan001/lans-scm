package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.lans.scm.common.OrderExecuteState;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName orders_sale
 */
@TableName(value ="orders_sale")
@Data
public class OrdersSale {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 门店,客户
     */
    @TableField(value = "customerName")
    private String customerName;

    @TableField(value = "customerAddress")
    private String customerAddress;

    @TableField(value = "saleMrpCode")
    private String saleMrpCode;

    /**
     * 
     */
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 交货日期
     */
    @DateTimeFormat(pattern="yyyy-MM-dd")
    @JsonFormat(pattern="yyyy-MM-dd",timezone = "GMT+8")
    @TableField(value = "deliveryDate")
    private Date deliveryDate;

    /**
     * 
     */
    @TableField(value = "createBy",fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 金额
     */
    @TableField(value = "sum")
    private BigDecimal sum;

    /**
     * 联系电话
     */
    @TableField(value = "linkphone")
    private String linkphone;


    @TableField(value = "saleMrpId")
    private Long saleMrpId;


    /**
     * 
     */
    @TableField(value = "code")
    private String code;

    /**
     * 备注
     */
    @TableField(value = "ps")
    private String ps;



    /**
     * 
     */
    @TableField(value = "customerId")
    private Integer customerId;

    @TableField(value = "settleCustomerId")
    private Integer settleCustomerId;

    @TableField(value = "settleCustomerName")
    private String settleCustomerName;

    /**
     * 
     */
    @TableField(value = "mdId")
    private Integer mdId;
    @TableField(value = "mdName")
    private String mdName;

    //机构可能是总部,可能是门店
//    @TableField(value = "settleDeptId")
//    private Integer settleDeptId;
//
//    @TableField(value = "settleDeptName")
//    private String settleDeptName;

    /**
     * 
     */
    @TableField(value = "outInvTime")
    private Date outInvTime;

    /**
     * 
     */
//    @TableField(value = "enterpriseId",fill = FieldFill.INSERT)
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    /**
     * 
     */
    @TableField(value = "saleToDeptId")
    private Integer saleToDeptId;
    /**
     * 销售给谁了
     */
    @TableField(value = "saleToDeptName")
    private String saleToDeptName;


    @TableField(value = "custTypeId")
    private Integer custTypeId;





    /**
     * 销售品的数量
     */
    @TableField(value = "count")
    private BigDecimal count;

    /**
     * 半成品数量
     */
    @TableField(value = "countBcp")
    private BigDecimal countBcp;

    @TableField(value = "countGift")
    private BigDecimal countGift;
    /**
     * 销售品的数量+配件的数量
     */
    @TableField(value = "countTotal")
    private Long countTotal;

    @TableField(value = "linkman")
    private String linkman;



    /**
     * 从哪个订单过来的(从门店的采购单)---给电子秤生成的单据先不用管
     */
    @TableField(value = "fromMdOrderId")
    private Long fromMdOrderId;


    /**
     * 单据属性:
     * 采购 ; 制造 ; 采购/制造
     */
    @TableField(value = "materialTypes")
    private String materialTypes;
    /**
     * 最终整单出库的时间
     */
    @TableField(value = "finalInvOutTime")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    private Date finalInvOutTime;

    /**
     * 是否全部出库了
     */
    @TableField(value = "allToChuku")
    private boolean allToChuku;

    /**
     * 执行状态:  未启动;完成中;已完成
     */
    @TableField(value = "executeState")
    private Integer executeState = OrderExecuteState.NOT;

    /**
     * 退货数量(累计)
     */
    @TableField(value = "returnCount")
    private BigDecimal returnCount = BigDecimal.ZERO;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @TableField("orderSource")
    private String orderSource = "INTERNAL";

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @TableField("hycOrderId")
    private String hycOrderId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @TableField("hycOrderCode")
    private String hycOrderCode;


    /**
     * 未出库,部分出库,已出库---出库结束
     */
//    @TableField(exist = false)
//    private Integer invOutState = InvOutState.NOT;
//
//    /**
//     * 未转生产,部分转生产,已转生产
//     */
//    @TableField(exist = false)
//    private Integer procesState;
//
//    /**
//     * 未转采购,部分转采购,已转采购
//     */
//    @TableField(exist = false)
//    private Integer purchaseState;

//    @TableField(value = "custTypeName")
    @TableField(exist = false)
    private String custTypeName;

    @TableField(exist = false)
    private String materialTypesStr;



    @TableField(exist = false)
    private List<OrderItemSale> list_items;

    @TableField(exist = false)
    private List<Goods> list_items_goods;



//    @TableField(exist = false)
//    private List<OrderItemSaleOut> list_items_out;
}