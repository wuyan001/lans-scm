package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.List;

/**
 * 
 * @TableName option_set
 */
@TableName(value ="option_set")
@Data
public class OptionSet {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "label")
    private String label;

    //企业id
    @TableField(value = "enterpriseId")
    private int enterpriseId;

    @TableField(value = "goodsTypeIds")
    private String goodsTypeIds;

    @TableField(exist = false)
    private List<OptionValue> values;

    @TableField(exist = false)
    private OptionValue value;

    @TableField(exist = false)
    private String goodsTypeNames;

    @TableField(exist = false)
    private List<Long> list_goodsTypeIds;
}