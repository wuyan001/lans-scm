package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.math.BigDecimal;
import java.util.List;

import com.lans.scm.common.PurchaseType;
import com.lans.scm.common.YsType;
import lombok.Data;

/**
 * 
 * @TableName order_item_purchase
 */
@TableName(value ="order_item_purchase")
@Data
public class OrderItemPurchase {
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
    @TableField(value = "unit")
    private String unit;


    @TableField(value = "multiUnit")
    private boolean multiUnit;

    /**
     * 
     */
    @TableField(value = "spec")
    private String spec;

    /**
     * 采购数量
     */
    @TableField(value = "purchaseCount")
    private BigDecimal purchaseCount;

    /**
     * 需求数量--也是占用量
     */
    @TableField(value = "requireCount")
    private BigDecimal requireCount;


    /**
     * 单据合并就累加-----采购入库时--转成库存占用量
     * 与pretask中的zyCount不一样
     */
    @TableField(value = "zyCount")
    private BigDecimal zyCount;

    /**
     * 档次采购剩余量---入库就不算了
     */
//    @TableField(value = "remainCount")
//    private BigDecimal remainCount;


    @TableField(value = "enterpriseId",fill = FieldFill.INSERT_UPDATE)
    private Integer enterpriseId;


    /**
     * 
     */
    @TableField(value = "inventoryName")
    private String inventoryName;

    /**
     * 入库仓库
     */
    @TableField(value = "inventoryId")
    private Integer inventoryId;



    @TableField(value = "ysCount")
    private BigDecimal ysCount;
    @TableField(value = "ysPrice")
    private BigDecimal ysPrice;
    @TableField(value = "ysSum")
    private BigDecimal ysSum;
    @TableField(value = "ysTime")
    private String ysTime;
    @TableField(value = "ysType")
    private int ysType = YsType.INIT;

    /**
     * 入库时间
     */
//    @TableField(value = "storageTime")
//    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
//    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
//    private Date storageTime;

    /**
     * 采购价格
     */
    @TableField(value = "price")
    private BigDecimal price;

    /**
     * 父级id
     * 采购订单的详单中对应的采购申请单中的详单----采购申请单会合并
     */
    @TableField(value = "pids")
    private String pids;

    /**
     * 一对一采购验收单使用
     * 总部采购验收详单------总部采购详单
     * 门店采购验收详单-----总部采购详单
     */
    @TableField(value = "relationId")
    private Long relationId;

    /**
     * 下级id
     * 对应采购订单详单的id
     * 采购申请单中的详单-----合并后-----配置上供应商----转成采购订单中的详单的id
     */
    @TableField(value = "childrenPurchaseItemId")
    private Long childrenPurchaseItemId;


    /**
     * 下级id
     * 对应采购验收详单的id
     * ---采购订单----采购验收单-----一一对应的关系
     */
    @TableField(value = "childrenYsItemId")
    private Long childrenYsItemId;





    /**
     * 下下级id
     * 对应的采购入库单的详单id
     * 采购申请单中的详单-----合并后-----配置上供应商----转成采购订单中的详单的id------
     * -----采购入库单---->选单采购订单---->再合并---->又会生成采购入库单---这里对应着采购入库单的详单id
     */
    @TableField(value = "childrenRukuItemId")
    private Long childrenRukuItemId;


    /**
     * 生成采购订单后的id
     */
    @TableField(value = "orderId")
    private Long orderId;

//    /**
//     * 生成采购入库单的id
//     */
//    @TableField(value = "rkOrderId")
//    private Long rkOrderId;



    /**
     * 采购优先级
     */
    @TableField(value = "priorityLevel")
    private Integer priorityLevel;

    /**
     * 
     */
    @TableField(value = "supplierId")
    private Integer supplierId;
    /**
     * 供应商
     */
    @TableField(value = "supplierName")
    private String supplierName;

    /**
     * 来源业务类型
     */
//    @TableField(value = "fromTypes")
//    private String fromTypes;


    @TableField(value = "materialTypes")
    private String materialTypes;






    /**
     * 金额
     */
    @TableField(value = "sum")
    private BigDecimal sum;

    /**
     * 
     */
    @TableField(value = "ptmId")
    private Long ptmId;

    /**
     * 
     */
    @TableField(value = "ptId")
    private Long ptId;

    /**
     * 采购申请单---只有ptId,ptmId
     * 采购订单,采购入库单--使用ptmIds,ptIds---因为这些单子都会进行合并
     */
    @TableField(value = "ptmIds")
    private String ptmIds;
    @TableField(value = "ptIds")
    private String ptIds;





    @TableField(exist = false)
    private String mobile;


//    @TableField(exist = false)
//    private BigDecimal ratio;


    @TableField(value = "orderItemSaleIds")
    private String orderItemSaleIds;
    @TableField(value = "orderSaleIds")
    private String orderSaleIds;
    @TableField(value = "orderItemSaleIdsZy")
    private String orderItemSaleIdsZy;

    //总部采购订单--关联的门店采购详单
    @TableField(value = "fromMdOrderItemIds")
    private String fromMdOrderItemIds;

    //门店的验收单--对应门店的订货单id--门店验收单使用
//    @TableField(value = "fromMdOrderItemId")
//    private Long fromMdOrderItemId;


    /**
     * 关联的要货单
     */
//    @TableField(value = "orderYhIds")
//    private String orderYhIds;
//    @TableField(value = "orderItemYhIds")
//    private String orderItemYhIds;
//    @TableField(value = "orderItemYhIdsZy")
//    private String orderItemYhIdsZy;

    @TableField(value = "type")
    private Integer type = PurchaseType.request;



    @TableField(exist = false)
    private List<OrderItemPurchase> list_children;


    @TableField(exist = false)
    private List<OrderItemSale> list_item_sale;
}