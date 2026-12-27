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
 * @TableName order_item_saleinvout
 */
@TableName(value ="order_item_saleinvout")
@Data
public class OrderItemSaleOut {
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
    @TableField(value = "goodsUnit")
    private String goodsUnit;

    /**
     * 
     */
    @TableField(value = "goodsSpec")
    private String goodsSpec;


    @TableField(value = "orderCount")
    private BigDecimal orderCount;


    @TableField(value = "sum")
    private BigDecimal sum;
    /**
     * 出库数量
     */
    @TableField(value = "invOutCount")
    private BigDecimal invOutCount;

    /**
     * 退货数量(累计已退货数量)
     */
    @TableField(value = "returnCount")
    private BigDecimal returnCount = BigDecimal.ZERO;

    /**
     * 
     */
    @TableField(value = "inventoryId")
    private Integer inventoryId;

    /**
     * 出库仓库
     */
    @TableField(value = "inventoryName")
    private String inventoryName;

    /**
     * 
     */
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    private Date createTime;



    /**
     * 交货日期
     */
    @DateTimeFormat(pattern="yyyy-MM-dd")
    @JsonFormat(pattern="yyyy-MM-dd",timezone = "GMT+8")
    @TableField(value = "deliveryDate")
    private Date deliveryDate;

    /**
     * 仓库现存量
     */
    @TableField(value = "inventoryCount")
    private BigDecimal inventoryCount;

    @TableField(value = "price")
    private BigDecimal price;

    /**
     * 出库后仓库的结余数量
     * 数据库为生成列(inventoryCount - invOutCount),禁止参与insert/update
     */
    @TableField(value = "jyCount", insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private BigDecimal jyCount;

    /**
     * 关联的销售出库详单中的id
     */
//    @TableField(value = "saleItemIds")
//    private String saleItemIds;

    @TableField(value = "saleItemId")
    private Long saleItemId;
    @TableField(value = "orderId")
    private Long orderId;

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
    /**
     * 序列号
     */
    @TableField(value = "serialCodes")
    private String serialCodes;

    @TableField(value = "serialCodeIds")
    private String serialCodeIds;

    /**
     * 退货的序列号id(逗号分隔)
     */
    @TableField(value = "returnSerialCodeIds")
    private String returnSerialCodeIds;

    /**
     * 退货的序列号(逗号分隔)
     */
    @TableField(value = "returnSerialCodes")
    private String returnSerialCodes;


    @TableField(value = "tempPid")
    private Long tempPid;
    @TableField(value = "tempId")
    private Long tempId;
    @TableField(value = "saleType")
    private Integer saleType;

//    @TableField(exist = false)
//    private Long saleItemId; //临时使用---el-table中作为key使用----el-table中如果没有key--默认使用索引作为key

//    @TableField(exist = false)
//    private Long saleOrderId;

    @TableField(exist = false)
    private String processName;

    @TableField(exist = false)
    private String customerName;

    @TableField(exist = false)
    private Long customerId;


    @TableField(exist = false)
    private BigDecimal inventoryZyCount = new BigDecimal("0");//当前物料或者部件----库存的占用量
    @TableField(exist = false)
    private BigDecimal purchaseInTransitCount = new BigDecimal("0");//采购在途量
    @TableField(exist = false)
    private BigDecimal purchaseInTransitZyCount = new BigDecimal("0");//采购在途占用量

    @TableField(exist = false)
    private BigDecimal outInvTotalCount = BigDecimal.ZERO; //出库总数量


    @TableField(exist = false)
    private BigDecimal suggestProcessCount = new BigDecimal("0");//建议生产量

    @TableField(exist = false)
    private BigDecimal suggestPurchaseCount = new BigDecimal("0");//建议采购量

    @TableField(exist = false)
    private BigDecimal noOutCount = new BigDecimal("0");//未出库数量


    @TableField(exist = false)
    private List<TaskSerialProduct> list_serial_products;

    /**
     * 本次可退货数量
     */
    @TableField(exist = false)
    private BigDecimal returnableCount = BigDecimal.ZERO;

    /**
     * 本次可退货的序列号
     */
    @TableField(exist = false)
    private List<TaskSerialProduct> list_returnable_serials;

    /**
     * 已退的序列号(出库单详情页展示)
     */
    @TableField(exist = false)
    private List<TaskSerialProduct> list_return_serials;
}