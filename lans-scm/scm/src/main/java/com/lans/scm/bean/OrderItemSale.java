package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 *
 * @TableName order_item_sale
 */
@TableName(value = "order_item_sale")
@Data
public class OrderItemSale {
    /**
     *
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     *
     */
    @TableField(value = "goodsName")
    private String goodsName;

    @TableField(value = "ptId")
    private Long ptId;

    @TableField(value = "purchaseItemId")
    private Long purchaseItemId;

    /**
     * 占用的:
     * 1:销售时候,领用---生成的占用
     * 2:销售时候,库存不够---发起采购----采购入库后,生成的占用
     */
    @TableField(value = "inventoryZyIds")
    private String inventoryZyIds;

    /**
     *
     */
    @TableField(value = "goodsUnit")
    private String goodsUnit;

    /**
     * 这个销售出库详单--是否已经完成出库了
     * 使用处:销售出库时候
     * 没有出够货---是否已关闭----用来更新销售订单的状态---还有占用量计算的逻辑(占用量计算--有bug)
     */
    @TableField(value = "outInvClosed")
    private boolean outInvClosed;



    /**
     *
     */
    @TableField(value = "goodsSpec")
    private String goodsSpec;

    /**
     *
     */
    @TableField(value = "goodsId")
    private Integer goodsId;


    @TableField(value = "multiUnit")
    private boolean multiUnit;


    /**
     * 订货数量
     */
    @TableField(value = "orderCount")
    private BigDecimal orderCount;

    /** 创建时间 **/
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private java.util.Date createTime;

    /**
     * 出库总数量--会分批出库---累计出库量
     */
    @TableField(value = "outInvTotalCount")
    private BigDecimal outInvTotalCount = BigDecimal.ZERO;

    /**
     * 退货数量---累计已退货数量
     */
    @TableField(value = "returnCount")
    private BigDecimal returnCount = BigDecimal.ZERO;


    /**
     * mrp计算时候的需求量
     */
    @TableField(value = "mrpRequireCount")
    private BigDecimal mrpRequireCount ;



    /**
     * 未出库,部分出库,已出库
     */
//    @TableField(value = "outInvState")
//    private Integer outInvState;
//
//    /**
//     * 未采购,部分采购,已采购
//     */
//    @TableField(value = "purchaseState")
//    private Integer purchaseState;




    @TableField(value = "saleType")
    private Integer saleType;

    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    /**
     * 已下单采购数量
     */
//    @TableField(value = "purchaseCount")
//    private BigDecimal purchaseCount;
//    /**
//     * 已下单生产数量
//     */
//    @TableField(value = "placeOrderCount")
//    private BigDecimal placeOrderCount;


    @TableField(value = "lyCount")
    private BigDecimal lyCount;




    /**
     * 未生产,部分生产,已生产
     */
//    @TableField(value = "processState")
//    private Integer processState;

    @TableField(value = "mdId")
    private Integer mdId;

    /**
     * 对应门店的采购详单----对应档口的单据
     */
    @TableField(value = "fromOrderItemId")
    private Long fromOrderItemId;

    /**
     *对应门店的采购详单的详单---对应档口的详单
     */
    @TableField(value = "fromOrderItemIds")
    private String fromOrderItemIds;



    @TableField(value = "customerId")
    private Integer customerId;


    @TableField(value = "settleCustomerId")
    private Integer settleCustomerId;
    @TableField(value = "settleCustomerName")
    private String settleCustomerName;

    /**
     * 单价
     */
    @TableField(value = "price")
    private BigDecimal price;

    /**
     * 金额
     */
    @TableField(value = "itemSum")
    private BigDecimal itemSum;

    /**
     * 销售单id
     */
    @TableField(value = "orderId")
    private Long orderId;




    @TableField(value = "customerName")
    private String customerName;

    @TableField(value = "purchaseState")
    private String purchaseState;

    @TableField(value = "processState")
    private String processState;

    /**
     * 物料属性
     * 1:自加工,2:外加工,3:销售,采购
     */
    @TableField(value = "materialTypes")
    private String materialTypes;
    /**
     * 是否有序列号
     */
    @TableField(value = "sn")
    private boolean sn;
//    /**
//     * 序列号
//     */
//    @TableField(value = "serialCodes")
//    private String serialCodes;


    /**
     * 交货日期
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(value = "deliveryDate")
    private Date deliveryDate;





    /**
     * 时间戳---pc端生辰的时间戳----用来表示销售品和配件之间的上下级关系---使用成序号了
     * 1:销售品,2:配件,3:赠品
     * 没有使用pid---因为同一个货品时---pid不好确定
     */
    @TableField(value = "tempPid")
    private Long tempPid;
    @TableField(value = "tempId")
    private Long tempId;

    @TableField(value = "custTypeId")
    private Integer custTypeId;

    /**
     * 畅捷通销售订单明细ID（orderItems[].id），仅由好业财同步模块写入，用于出库回写关联来源明细
     */
    @TableField(value = "hycOrderDetailId")
    private String hycOrderDetailId;




    @TableField(value = "spuId")
    private Integer spuId;

    @TableField(value = "spuName")
    private String spuName;


    @TableField(exist = false)
    private String custTypeName;



    @TableField(exist = false)
    private long customerCount;

    @TableField(exist = false)
    private long goodsCount;

    @TableField(exist = false)
    private long orderReceiptCount;



    @TableField(exist = false)
    private Integer inventoryId;
    @TableField(exist = false)
    private String inventoryName;


    @TableField(exist = false)
    private String deliveryAddress;
    @TableField(exist = false)
    private String mdName;


    @TableField(exist = false)
    private String linkman;
    @TableField(exist = false)
    private String mobile;
    @TableField(exist = false)
    private String address;

    @TableField(exist = false)
    private String createTimeStr;

    /**
     * 可执行数量---本次应当出库数量
     */
    @TableField(exist = false)
    private BigDecimal invOutCount;
    @TableField(exist = false)
    private BigDecimal currInvOutCount;

    @TableField(exist = false)
    private BigDecimal itemSum2; //动态金额


    @TableField(exist = false)
    private BigDecimal inventoryCount = new BigDecimal("0");//仓库现存量
    @TableField(exist = false)
    private BigDecimal inventoryAvailableCount = new BigDecimal("0");//当前物料或者部件----库存可用量
    @TableField(exist = false)
    private BigDecimal total_place_count = new BigDecimal("0");//当前物料或者部件----已下单量
    @TableField(exist = false)
    private BigDecimal total_purchase_count = new BigDecimal("0");//当前物料或者部件----已采购量

    @TableField(exist = false)
    private BigDecimal noOutCount = new BigDecimal("0");//未出库数量


    @TableField(exist = false)
    private BigDecimal suggestProcessCount = new BigDecimal("0");//建议生产量
    @TableField(exist = false)
    private BigDecimal suggestPurchaseCount = new BigDecimal("0");//建议采购量
    @TableField(exist = false)
    private BigDecimal suggestInvOutCount = new BigDecimal("0");//建议出库量






    @TableField(exist = false)
    private BigDecimal inventoryZyCount = new BigDecimal("0");//当前物料或者部件----库存的占用量
    @TableField(exist = false)
    private BigDecimal purchaseInTransitCount = new BigDecimal("0");//采购在途量
    @TableField(exist = false)
    private BigDecimal purchaseInTransitZyCount = new BigDecimal("0");//采购在途占用量

    @TableField(exist = false)
    private BigDecimal suggestPurchaseCountCustom = new BigDecimal("0");//建议采购后--他自己又自定义了一个值


    @TableField(exist = false)
    private String processName;



    @TableField(exist = false)
    private List<Long> list_serial_product_ids;

    @TableField(exist = false)
    private List<String> list_serial_product_codes;

    @TableField(exist = false)
    private List<OrderItemSale> list_children;

    /**
     * 本次可退货数量 = 累计出库量 - 累计已退货数量
     */
    @TableField(exist = false)
    private BigDecimal returnableCount = BigDecimal.ZERO;

    /**
     * 本次可退货的序列号
     */
    @TableField(exist = false)
    private List<TaskSerialProduct> list_returnable_serials;



}