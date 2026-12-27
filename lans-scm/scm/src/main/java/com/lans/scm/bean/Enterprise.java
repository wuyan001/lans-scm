package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;
import com.lans.scm.common.EnterpriseType;

import java.io.Serializable;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName enterprise
 */
@TableName(value ="enterprise")
@Data
public class Enterprise implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 企业名称
     */
    @TableField(value = "enterpriseName")
    private String enterpriseName;

    /**
     * 联系人
     */
    @TableField(value = "linkman")
    private String linkman;

    /**
     * 联系电话
     */
    @TableField(value = "mobile")
    private String mobile;

    /**
     * 创建时间
     */
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 到期时间
     */
    @TableField(value = "expireTime")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    private Date expireTime;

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
     * 密码
     */
    @TableField(value = "uid")
    private int uid;

    @TableField(value = "deptId")
    private int deptId;

    /**
     * 所属行业 1餐饮业 2制造业
     */
    @TableField(value = "enterpriseType")
    private Integer enterpriseType = EnterpriseType.CANYIN;

    /**
     * 
     */
    @TableField(value = "ps")
    private String ps;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}