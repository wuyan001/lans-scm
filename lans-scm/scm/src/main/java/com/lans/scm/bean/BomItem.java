package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lans.scm.common.BomItemType;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 
 * @TableName bom_item
 */
@TableName(value ="bom_item")
@Data
public class BomItem {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "pid")
    private Integer pid;


    @TableField(value = "hasReplace")
    private boolean hasReplace;

    /**
     * 当前bom中的物料---对应的物料id
     */
    @TableField(value = "goodsId")
    private Long goodsId;
    /**
     * 净料量
     */
    @TableField(value = "count")
    private BigDecimal count;

    /**
     * 毛料量
     */
    @TableField(value = "rawCount")
    private BigDecimal rawCount;

    /**
     * 净料率---默认100
     */
    @TableField(value = "netRate")
    private BigDecimal netRate = new BigDecimal("100");

    /**
     * 属性:主料,辅料,调料,油气---默认主料
     */
    @TableField(value = "type")
    private Integer type = BomItemType.MAIN;

    @TableField(exist = false)
   private Goods goods;


//    @TableField(exist = false)
//    private int replaceCount;

    @TableField(exist = false)
    private List<GoodsBomReplace> list_replaces;


    @TableField(exist = false)
    private List<BomItem> list_items;

}