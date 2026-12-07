package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Data;

/**
 * 门店清单
 */
@TableName(value ="goods_list")
@Data
public class GoodsList implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    /**
     * 机构id
     */
    @TableField(value = "deptId")
    private Integer deptId;

    /**
     * 门店id
     */
    @TableField(value = "mdId")
    private Integer mdId;

    /**
     * 商品id
     */
    @TableField(value = "goodsId")
    private int goodsId;
    /**
     * 用户id
     */
    @TableField(value = "uid")
    private int uid;

    /**
     * 大类id
     */
    @TableField(value = "cate1Id")
    private int cate1Id;
    /**
     * 次类id
     */
    @TableField(value = "cate2Id")
    private int cate2Id;


    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}