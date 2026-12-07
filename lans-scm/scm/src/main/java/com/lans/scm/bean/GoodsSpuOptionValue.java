package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 
 * @TableName goods_spu_option_value
 */
@TableName(value ="goods_spu_option_value")
@Data
public class GoodsSpuOptionValue {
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
    @TableField(value = "spuId")
    private Long spuId;

    /**
     * 
     */
    @TableField(value = "optionId")
    private Long optionId;

    /**
     * 
     */
    @TableField(value = "optionValueId")
    private Integer optionValueId;
}