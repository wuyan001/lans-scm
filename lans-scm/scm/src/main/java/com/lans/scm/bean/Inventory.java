package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import lombok.Data;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 
 * @TableName inventory
 */
@TableName(value ="inventory")
@Data
public class Inventory implements Serializable {
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 名称
     */
    @TableField(value = "inventoryName")
    private String inventoryName;




    /**
     * 机构id(门店,配送中心)
     */
    @TableField(value = "deptId")
    private int deptId;



    /**
     * 电话
     */
    @TableField(value = "mobile")
    private String mobile;

    /**
     * 账号
     */
    @TableField(value="account")
    private String account;

    /**
     * 密码
     */
    @TableField(value="password")
    private String password;

    /**
     * 联系人
     */
    @TableField(value="linkman")
    private String linkman;

    /**
     * 企业id
     */
    @TableField(value="enterpriseId")
    private int enterpriseId;

    @TableField("code")
    private String code;

    @TableField("status")
    private Integer status = 1;

    /**
     * HYC外部业务编码
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @TableField("hycCode")
    private String hycCode;

    /**
     * 所属门店
     */
    @TableField(exist = false)
    private String mdName;

    /**
     * 配送中心所属门店ids
     */
    @TableField(exist = false)
    private List<Integer> list_mdIds = new ArrayList();


    @TableField(exist = false)
    private List<InventoryItems> list_items;


    /**
     * 配送中心所属门店名称
     */
    @TableField(exist = false)
    private String mdNames;

    /**
     * 供货品类个数
     */
    @TableField(exist = false)
    private long count_items;

    /**
     * 库存成本金额
     */
    @TableField(exist = false)
    private String sum_cost;



    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}