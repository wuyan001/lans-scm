package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.lans.scm.common.CustomerAttr;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;
import java.util.List;

/**
 * 
 * @TableName customer
 */
@TableName(value ="customer")
@Data
public class Customer {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 
     */
    @TableField(value = "name")
    private String name;

    @TableField(value = "jp")
    private String jp;

    /**
     * 
     */
//    @TableField(value = "enterpriseId",fill = FieldFill.INSERT)
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    /**
     * 备注
     */
    @TableField(value = "ps")
    private String ps;

    /** 创建时间 **/
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private Date createTime;

    @TableField(value = "createBy",fill = FieldFill.INSERT)
    private String createBy;


    /**
     * 编码
     */
    @TableField(value = "code")
    private String code;

    /**
     * HYC外部业务编码
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @TableField(value = "hycCode")
    private String hycCode;

    @TableField(value = "custTypePath")
    private String custTypePath;

    @TableField(value = "mobile")
    private String mobile;
    @TableField(value = "linkman")
    private String linkman;
    @TableField(value = "address")
    private String address;

    @TableField(value = "detailAddress")
    private String detailAddress;

    /**
     * 客户类别
     */
    @TableField(value = "custTypeId")
    private Integer custTypeId;


    /**
     * 客户属性:
     * 1:终端客户
     * 2:渠道客户
     * 3:合作伙伴
     */
    @TableField(value = "custAttr")
    private int custAttr = CustomerAttr.ZHOGNDUAN;

    /**
     * 哪个机构的客户
     */
    @TableField(value = "deptId")
    private Integer deptId;

    /**
     * 区域id
     */
    @TableField(value = "custAreId")
    private Long custAreId;

    @TableField(value = "parentId")
    private Integer parentId;

    @TableField("status")
    private Integer status = 1;



    @TableField(exist = false)
    private String deptName;
    @TableField(exist = false)
    private String areName;
    @TableField(exist = false)
    private String custTypeName;


    @TableField(exist = false)
    private List<SettleCustomer> list_settle_customer;
}