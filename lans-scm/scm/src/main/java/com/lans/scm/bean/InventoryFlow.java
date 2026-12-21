package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName inventory_item_detail
 */
@TableName(value ="inventory_flow")
@Data
public class InventoryFlow implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "goodsId")
    private Long goodsId;

    @TableField(value = "goodsTypeId")
    private Integer goodsTypeId;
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
     * 称重单位
     */
    @TableField(value = "goodsUnit")
    private String goodsUnit;

    /**
     * 
     */
    @TableField(value = "count")
    private String count;

    /**
     * 
     */
    @TableField(value = "afterStoreCount")
    private String afterStoreCount;

    @TableField(value = "beforeStoreCount")
    private String beforeStoreCount;

    @TableField(value = "beforeCostPrice")
    private String beforeCostPrice;

    @TableField(value = "afterCostPrice")
    private String afterCostPrice;

    /**
     * 当前货品变动时的单价
     */
    @TableField(value = "price")
    private String price;

    /**
     * 对应:InventoryFlowType
     */
    @TableField(value = "type")
    private Integer type;


    @TableField(value = "enterpriseId",fill = FieldFill.INSERT_UPDATE)
    private Integer enterpriseId;

    /**
     * 
     */
    @TableField(value = "ps")
    private String ps;

    @TableField(value = "daycare")
    private boolean daycare;




    /**
     * 
     */
    @TableField(value = "inventoryId")
    private Integer inventoryId;

    @TableField(value = "inventoryItemId")
    private Integer inventoryItemId;


    @TableField(value = "createTime",fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    @TableField(value = "updateBy",fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 触发方--可以是机构可以是人员---指的是哪里触发的
     */
    @TableField(value = "triggerSource")
    private String triggerSource;

    @TableField(value = "goodsCode")
    private String goodsCode;

    /**
     * 触发引起的单据编号
     */
    @TableField(value = "triggerOrderCode")
    private String triggerOrderCode;

    @TableField(value = "inventoryName")
    private String inventoryName;

    /**
     * 入库,领料,盘点
     *  入库:入库详单id
     *  领料:出库详单id
     */
    @TableField(value = "itemId")
    private Long itemId;

    /**
     *入库,领料,盘点
     * 入库:门店id
     * 领料: 门店id,档口id (门店时,有门店id与档口id)
     * 盘点:门店id,配送中心id
     */
    @TableField(value = "deptId")
    private Long deptId;


    @TableField(exist = false)
    private String  totalMoney;

    @TableField(exist = false)
    private String  totalCount;

    @TableField(exist = false)
    private String typeStr;




    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}