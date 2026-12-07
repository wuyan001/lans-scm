package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Data;

/**
 * 配送中心---同一个货品----针对不同的门店----会有不同的价格
 */
@TableName(value ="supplier_goodsmd")
@Data
public class SupplierGoodsMd implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 外键
     */
    @TableField(value = "supplierGoodsId")
    private int supplierGoodsId;

    /**
     * 
     */
    @TableField(value = "mdId")
    private Integer mdId;

    /**
     * 价格
     */
    @TableField(value = "goodsPrice")
    private String goodsPrice;




    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}