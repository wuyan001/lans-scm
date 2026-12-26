package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.common.InventoryFlowType;
import com.lans.scm.common.OrderType;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName orderschuku
 */
@TableName(value ="orderschuku")
@Data
public class OrderChuku implements Serializable {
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
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    private Date createTime;


    @TableField(value = "plainTime")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    private Date plainTime;

    /**
     * 关联验收单id
     */
    @TableField(value = "orderId")
    private long orderId;


    @TableField(value = "deptId")
    private int deptId;

    @TableField(value = "code")
    private String code;

    @TableField(value = "ps")
    private String ps;

    @TableField(value = "type")
    private int type = InventoryFlowType.PICK;

    /**
     * 
     */
    @TableField(value = "count")
    private String count;

    /**
     * 出库时间
     */
    @TableField(value = "outboundTime")
    private String outboundTime;


    @TableField(exist = false)
    private OrdersPick orderPick;

    @TableField(exist = false)
    private String sum;

    @TableField(exist = false)
    private Order orderYs;


    @TableField(exist = false)
    private List<OrderItemChuku> list_items;




    @TableField(exist = false)
    private static final long serialVersionUID = 1L;


}