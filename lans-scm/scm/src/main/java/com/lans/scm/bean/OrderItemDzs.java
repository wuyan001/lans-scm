package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Data;

/**
 * 
 * @TableName order_item_dzs
 */
@TableName(value ="order_item_dzs")
@Data
public class OrderItemDzs implements Serializable {
    /**
     * id
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 验收详单id(一对一)
     */
    @TableField(value = "ysItemId")
    private Long ysItemId;

    /**
     * 验收单据id
     */
    @TableField(value = "ysOrderId")
    private Long ysOrderId;

    @TableField(value = "uname")
    private String uname;

    /**
     * 对账时间
     */
    @TableField(value = "dzTime")
    private String dzTime;

    /**
     * 对账备注
     */
    @TableField(value = "dzPs")
    private String dzPs;

    /**
     * 订单量
     */
    @TableField(value = "dzOrderCount")
    private String dzOrderCount;

    /**
     * 对账价格
     */
    @TableField(value = "dzPrice")
    private String dzPrice;

    /**
     * 实收价格
     */
    @TableField(value = "actualPrice")
    private String actualPrice;
    /**
     * 用户id
     */
    @TableField(value = "uid")
    private int uid;

    /**
     * 哪一方生成的
     * 1:门店
     */
    @TableField(value = "roleType")
    private int roleType;

    /**
     * 单据类型----对应OrderItemDzType
     */
    @TableField(value = "type")
    private int type;


    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}