package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.lans.scm.common.SupplierType;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName supplier
 */
@TableName(value ="supplier")
@Data
public class Supplier implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 供应商名称
     */
    @TableField(value = "supplierName")
    private String supplierName;
    @TableField(value = "code")
    private String code;

    /**
     * HYC外部业务编码
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @TableField(value = "hycCode")
    private String hycCode;

    /**
     * 地址
     */
    @TableField(value = "address")
    private String address;
    /**
     * 详细地址
     */
    @TableField(value = "detailAddress")
    private String detailAddress;

    /**
     * 联系人
     */
    @TableField(value = "linkman")
    private String linkman;


    /**
     * 电话
     */
    @TableField(value = "mobile")
    private String mobile;

    /**
     * 状态（1正常 0停用）
     */
    @TableField(value = "status")
    private Integer status;


    /**
     * 标签
     */
    @TableField(value = "tag")
    private String tag;

    /**
     * 级别
     */
    @TableField(value = "level")
    private Integer level;

    /**
     * 备注
     */
    @TableField(value = "ps")
    private String ps;

    /**
     * 删除状态：1、已删除 0、未删除
     */
    @TableField(value = "deleteStatus")
    private Integer deleteStatus;

    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private Date createTime;

    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "updateTime",fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    /**
     * 
     */
    @TableField(value = "create_by",fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 
     */
    @TableField(value = "update_by",fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 账号
     */
    @TableField(value = "account")
    private String account;
    /**
     * 密码
     */
    @TableField(value = "password")
    private String password;

    /**
     * 企业id
     */
    @TableField(value = "enterpriseId")
    private int enterpriseId;

    /**
     * 类别:总部供应商；本地供应商；配送中心
     */
    @TableField(value = "type")
    private int type = SupplierType.NORMAL;

    /**
     * 类别：蔬菜供应商；水果供应商
     */
    @TableField(value = "supplierTypeId")
    private int supplierTypeId;


    /**
     * 关联商品数量
     */
    @TableField(exist = false)
    private long relaGoodsCount;

    /**
     * 关联门店数量
     */
    @TableField(exist = false)
    private long relaShopCount;

    /**
     * 分配过来的订单金额
     */
    @TableField(exist = false)
    private String temp_orderSum;


    @TableField(exist = false)
    private String supplierTypeName;


    /**
     * 供应商匹配到的详单
     */
    @TableField(exist = false)
    private List<OrderItem> list_orderItems;

    /**
     * 供应商下的门店中的商品---盘点时候用---以供应商进行区分
     */
    @TableField(exist = false)
    private List<InventoryItems> list_invenItems;


    /**
     * 供应商涉及到的门店
     */
    @TableField(exist = false)
    private List<Dept> list_shops;


    /**
     * 供应商涉及到的门店id
     */
    @TableField(exist = false)
    private List<Integer> list_shop_ids;


//    /**
//     * 供应商寻源负责的商品---最低价的商品
//     */
//    @TableField(exist = false)
//    private List<XyItem> list_xyItems_min;




    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}