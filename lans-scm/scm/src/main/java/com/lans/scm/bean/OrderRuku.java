package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.common.InventoryFlowType;
import com.lans.scm.common.OrderType;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName ordersruku
 */
@TableName(value ="ordersruku")
@Data
public class OrderRuku implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "uid")
    private Integer uid;

    /**
     * 
     */
    @TableField(value = "uname")
    private String uname;

    /**
     * 
     */
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 关联验收单id
     */
    @TableField(value = "orderId")
    private long orderId;

    /**
     * 
     */
    @TableField(value = "count")
    private String count;

    /**
     * 
     */
    @TableField(value = "plainTime")
    private Date plainTime;

    /**
     * 
     */
    @TableField(value = "deptId")
    private Long deptId;

    /**
     * 
     */
    @TableField(value = "code")
    private String code;


    @TableField(value = "ysSum")
    private BigDecimal ysSum;

    /**
     * 入库类型
     * 验收入库,挑拨入库?
     */
    @TableField(value = "type")
    private int type = InventoryFlowType.YSRK;


    /**
     * 
     */
    @TableField(value = "ps")
    private String ps;

    /**
     * 入库时间
     */
    @TableField(value = "inboundTime")
    private String inboundTime;

    @TableField(exist = false)
    private Order orderYs;

    @TableField(exist = false)
    private String sum;


    @TableField(exist = false)
    private List<OrderItemRuku> list_items;


    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}