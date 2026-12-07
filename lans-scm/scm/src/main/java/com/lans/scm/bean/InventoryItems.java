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
 * @TableName inventory_items
 */
@TableName(value ="inventory_items")
@Data
public class InventoryItems implements Serializable {
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 货品id
     */
    @TableField(value = "goodsId")
    private Long goodsId;





    /**
     * 仓库id
     */
    @TableField(value = "inventoryId")
    private Integer inventoryId;

    /**
     * 机构id(门店,配送中心)
     */
    @TableField(value = "deptId")
    private long deptId;

    /**
     * 最新的供应商id
     */
    @TableField(value = "supplierId")
    private int supplierId;

    /**
     * 库存量
     */
    @TableField(value = "count")
    private String count ="0";


    /**
     * 是否是日配的---空入空出一下
     * 门店日配的也会进入仓库---但是又会自动再出去
     */
    @TableField(value = "daycare")
    private boolean daycare =false;
    /**
     * 更新时间
     */
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "updateTime",fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;


    /**
     * 更新者
     */
    @TableField(value = "updateBy",fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 企业id
     */
    @TableField(value = "enterpriseId")
    private int enterpriseId;

    /**
     * 最新的价格
     * 对于门店的仓库是采购价格
     * 对于配送中心的仓库也是采购价格，派送价格是从配送中心的供货清单中实时提取出来的
     */
//    @TableField(value = "lastPrice")
//    private String lastPrice;

    /**
     * 成本价格(加权平均+先进先出)
     */
    @TableField(value = "costPrice")
    private String costPrice;


    /**
     * 阈值:报警线
     */
    @TableField(value = "yuzhi")
    private String yuzhi;






    @TableField(exist = false)
    private Goods goods;

    @TableField(exist = false)
    private String goodsName;
    @TableField(exist = false)
    private String goodsCode;
    @TableField(exist = false)
    private String goodsSpec;
    @TableField(exist = false)
    private String goodsUnit;


    //盘点人名称---小程序提交盘点时使用---盘点单上的tag
    @TableField(exist = false)
    private int pdUid;

    //盘点人名称---小程序提交盘点时使用---盘点单上的tag
    @TableField(exist = false)
    private String pdUname;

    /**
     * 之前的库存量
     */
    @TableField(exist = false)
    private String beforeSoreCount ="0";
    /**
     * 最新的供应商名称
     */
    @TableField(exist = false)
    private String supplierName;

    @TableField(exist = false)
    private String beforeCostPrice;

    /**
     * 仓库名称
     */
    @TableField(exist = false)
    private String inventoryName;


    /**
     * 售价
     */
    @TableField(exist = false)
    private String salePrice;


    /**
     * 类别路径
     */
    @TableField(exist = false)
    private String goodsTypePath;

    @TableField(exist = false)
    private String goodsType;

    @TableField(exist = false)
    private String costMoney;

    /**
     * 临时备注
     */
    @TableField(exist = false)
    private String tempPs;



    @TableField(exist = false)
    private String deptName;




    @TableField(exist = false)
    private List<InventoryFlow> list_type_flow;




    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}