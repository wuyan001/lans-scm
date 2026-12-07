package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import lombok.Data;

/**
 * 
 * @TableName goods_sale_attach
 */
@TableName(value ="goods_sale_attach")
@Data
public class GoodsSaleAttach {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "saleGoodsId")
    private Long saleGoodsId;

    /**
     * 
     */
    @TableField(value = "attachGoodsId")
    private Long attachGoodsId;

    /**
     * 
     */
    @TableField(value = "attachGoodsCount")
    private BigDecimal attachGoodsCount;

    @TableField(exist = false)
    private  String attachGoodsName;
    @TableField(exist = false)
    private  String attachGoodsSpec;
    @TableField(exist = false)
    private  String attachGoodsUnit;
}