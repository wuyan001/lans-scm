package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.List;

@Data
@TableName(value = "dept")
public class Dept {

    /** 主键id **/
    @TableId(value = "id",type = IdType.AUTO)
    private Integer id;

    /** 删除状态：1、已删除 0、未删除 **/
    @TableField(value = "deleteStatus")
    private int deleteStatus;

    /** 创建时间 **/
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private java.util.Date createTime;

    /** 更新时间 **/
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "updateTime",fill = FieldFill.INSERT_UPDATE)
    private java.util.Date updateTime;

    /** 部门名称 **/
    @TableField(value = "dept_name")
    private String deptName;

    /** 门店地址 **/
    @TableField(value = "address")
    private String address;

    /** 显示顺序 **/
    @TableField(value = "order_num")
    private Integer orderNum;

    /** 负责人 **/
    @TableField(value = "manager")
    private String manager;

    /** 联系电话 **/
    @TableField(value = "phone")
    private String phone;

    /** 邮箱 **/
    @TableField(value = "email")
    private String email;

    /**
     * 门店与总部是否有结算关系----
     * 有的话,门店自己付钱,入门店自己的仓库
     * 没有的话,就是总部付钱,入总部的昂库
     */
    @TableField(value = "md2ZbSettleFlag")
    private boolean md2ZbSettleFlag = true;




    /** 部门状态（1正常 0停用） **/
    @TableField(value = "status")
    private Integer status = 1;

    /** 创建者 **/
    @TableField(value = "create_by",fill = FieldFill.INSERT)
    private String createBy;

    /** 更新者 **/
    @TableField(value = "update_by",fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /** 父部门ID **/
    @TableField(value = "parent_id")
    private Integer parentId;


    /** 类型  1:档口 2:门店 **/
    @TableField(value = "type")
    private Integer type;

    /** 企业id **/
    @TableField(value = "enterpriseId")
    private int enterpriseId;

    /** 门店下的配送单 **/
    @TableField(exist = false)
    private List<Order> list_orders_ps;


    /** 是否是供应商下的门店 **/
    @TableField(exist = false)
    private boolean belong_supplier;


    //配送中心送货,是否将他排除掉了
    @TableField(exist = false)
    private boolean exclude;


//    /** 供货清单中是否排除了当前门店 **/
//    @TableField(exist = false)
//    private boolean isExclude;



    /** 账号 **/
    @TableField(exist = false)
    private String account;
    /** 密码 **/
    @TableField(exist = false)
    private String password;


    /**
     * 供应商下同一个货品---不同门店---有不同的设置：比如价格等
     */
    @TableField(exist = false)
    private SupplierGoodsMd supplierGoodsMd;


    /** 上级部门名称 **/
    @TableField(exist = false)
    private String parentDeptName;


    @TableField(exist = false)
    private int inventoryId;
}
