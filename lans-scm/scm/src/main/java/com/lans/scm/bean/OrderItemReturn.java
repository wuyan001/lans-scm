package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Data;

/**
 * 
 * @TableName order_item_return
 */
@TableName(value ="order_item_return")
@Data
public class OrderItemReturn implements Serializable {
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
    @TableField(value = "goodsName")
    private String goodsName;

    /**
     * 
     */
    @TableField(value = "goodsSpec")
    private String goodsSpec;

    /**
     * 
     */
    @TableField(value = "goodsUnit")
    private String goodsUnit;

    /**
     * 退货价格
     */
    @TableField(value = "price")
    private String price;

    /**
     * 退货数量
     */
    @TableField(value = "count")
    private String count;

    /**
     * 退货金额
     */
    @TableField(value = "sum")
    private String sum;

    /**
     * 备注
     */
    @TableField(value = "ps")
    private String ps;

    /**
     * 
     */
    @TableField(value = "orderId")
    private Long orderId;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}