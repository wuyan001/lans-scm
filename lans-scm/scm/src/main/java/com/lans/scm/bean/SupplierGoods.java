package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;

import com.lans.scm.common.GoodsSourceType;
import lombok.Data;

/**
 * 
 * @TableName supplier_goods
 */
@TableName(value ="supplier_goods")
@Data
public class SupplierGoods implements Serializable {
    /**
     * id
     */
    @TableId(value = "id", type = IdType.AUTO)
    private  Long id;
    /**
     * 商品id
     */
    @TableField(value = "goodsid")
    private long goodsid;


    /**
     * 配送中心的字段
     * 排除的门店
     * 某个货品,在配送中心清单中----但是这个货品在某几个门店中却是用本地供应商配送
     */
    @TableField(value = "excludeMdIds")
    private String excludeMdIds;

    /**
     * 门店->配送中心->代送->日询价---询价时候允许多个总部供应商清单中都有此货品
     * 总部供应商的字段---日询价时候
     */
    @TableField(value = "isDefault")
    private boolean isDefault;

    /**
     * 供应商id
     */
    @TableField(value = "supplierid")
    private int supplierid;


    /**
     * 最新的报价
     */
    @TableField(value = "goodsPrice")
    private String goodsPrice = "0";


    /**
     * 配送中心的字段
     * 货源
     * 1：仓库------直送
     * 2：外采------代送
     */
    @TableField(value = "goodsSource")
    private int goodsSource = GoodsSourceType.WAREHOUSE;
    /**
     * 配送中心字段
     * 是否是日询价
     */
    @TableField(value = "dailyXj")
    private boolean dailyXj;
    /**
     * 商品名称
     */
    @TableField(exist = false)
    private String goodsName;


    /**
     * 商品规格
     */
    @TableField(exist = false)
    private String goodsSpec;


    /**
     * 商品标准单位
     */
    @TableField(exist = false)
    private String goodsBaseUnit;

    /**
     * 是否已绑定
     */
    @TableField(exist = false)
    private boolean isBind = true;

    /**
     * 供应商
     */
    @TableField(exist = false)
    private Supplier supplier;

    @TableField(exist = false)
    private String supplierName;
    /**
     * 供应商
     */
    @TableField(exist = false)
    private Goods goods;

    @TableField(exist = false)
    private String excludeMdTitle;


    /**
     * 仓库详单
     */
    @TableField(exist = false)
    private InventoryItems inventoryItems;

    @TableField(exist = false)
    private String inventoryName;

    @TableField(exist = false)
    private int inventoryId;

    @TableField(exist = false)
    private boolean standardPrice = true;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}