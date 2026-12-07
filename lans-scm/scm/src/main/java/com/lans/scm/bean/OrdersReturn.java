package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName ordersreturn
 */
@TableName(value ="ordersreturn")
@Data
public class OrdersReturn implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;


    @TableField(value = "code")
    private String code;



    @TableField(value = "createTime",fill = FieldFill.INSERT)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 发起退货的机构id
     */
    @TableField(value = "deptId")
    private Integer deptId;

    /**
     * 发起退货的机构名称
     */
    @TableField(value = "deptName")
    private String deptName;

    /**
     * 发起退货的用户id
     */
    @TableField(value = "uid")
    private Integer uid;

    /**
     * 发起退货的用户名称
     */
    @TableField(value = "userName")
    private String userName;

    /**
     * 直接退给供应商的id
     */
    @TableField(value = "supplierId")
    private Integer supplierId;

    /**
     * 直接退给供应商的名称
     */
    @TableField(value = "supplierName")
    private String supplierName;

    /**
     * 最终退给供应商的id
     * 门店退给配送中心--->配送中心再退给总部供应商
     */
    @TableField(value = "supplierId")
    private Integer supplierId2;

    /**
     * 最终退给供应商的名称
     * 门店退给配送中心--->配送中心再退给总部供应商
     */
    @TableField(value = "supplierName")
    private String supplierName2;

    /**
     * 退货品种数
     */
    @TableField(value = "count")
    private Integer count;

    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    /**
     * 退货金额数
     */
    @TableField(value = "sum")
    private String sum;


    @TableField(exist = false)
    private List<OrderItemReturn> list_items;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}