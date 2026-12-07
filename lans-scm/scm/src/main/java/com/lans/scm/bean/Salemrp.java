package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName salemrp
 */
@TableName(value ="salemrp")
@Data
public class Salemrp {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "name")
    private String name;
    @TableField(value = "code")
    private String code;
    /**
     * 几个销售订单
     */
    @TableField(value = "saleOrderCount")
    private Integer saleOrderCount;

    /**
     * 
     */
    @TableField(value = "saleOrderIds")
    private String saleOrderIds;


//    @TableField(value = "yhOrderCount")
//    private Integer yhOrderCount;
//    @TableField(value = "yhOrderIds")
//    private String yhOrderIds;




    @TableField(value = "ptIds")
    private String ptIds;

    /**
     * 申购单id
     */
    @TableField(value = "sgId")
    private Long sgId;



    /** 创建时间 **/
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private java.util.Date createTime;

    /**
     * 
     */
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    @TableField(exist = false)
    private List<OrderItemSale> list_sale_items;

    @TableField(exist = false)
    private List<OrderItem> list_yh_items;
}