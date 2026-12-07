package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;

import com.lans.scm.common.GoodsUnitType;
import lombok.Data;

/**
 * 
 * @TableName goods_unit
 */
@TableName(value ="goods_unit")
@Data
public class GoodsUnit implements Serializable {
    /**
     * 商品id
     */
    @TableField(value = "goodId")
    private Integer goodId;

    /**
     * 标准单位
     */
    @TableField(value = "unit_base_id")
    private Integer unitBaseId;

    /**
     * 当前单位
     */
    @TableField(value = "unit_id")
    private Integer unitId;



    /**
     * 当前单位/标准单位
     */
    @TableField(value = "ratio")
    private BigDecimal ratio;
    /**
     * 1:标准单位,3:订货单位---现在没有发挥作用呢
     */
    @TableField(value = "type")
    private Integer type = GoodsUnitType.BASE.getType();





    /**
     * 标准单位名称
     */
    @TableField(exist = false)
    private String baseUnitName;
    /**
     * 当前单位名称
     */
    @TableField(exist = false)
    private String currUnitName;


    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}