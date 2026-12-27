package com.lans.scm.bean;


import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AccessLevel;
import lombok.Data;
import lombok.Getter;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serializable;
import java.util.Collection;
import java.util.Date;
import java.util.List;

@Data
@TableName("user")
public class User implements Serializable, UserDetails {
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    @TableField(value = "nickname")
    private String nickname;

    @TableField(value = "username")
    private String username;

    @TableField(value = "password")
    private String password;

    //删除状态：0、已删除 1、未删除
    @TableField(value = "deleteStatus")
    private int deleteStatus;
    //企业id
    @TableField(value = "enterpriseId")
    private int enterpriseId;

    @TableField(value = "enabled")
    @Getter(AccessLevel.NONE) //不生成getEnabled 因为继承了SpringSecurity的UserDetails 有isEnabled
    private boolean enabled = true;


    @TableField(value = "createTime", fill = FieldFill.INSERT)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @TableField(value = "updateTime", fill = FieldFill.INSERT_UPDATE)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    @TableField(value = "createBy", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "updateBy", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;
    /**
     * 手机号
     **/
    @TableField(value = "mobile")
    private String mobile;

    /**
     * 邮箱
     **/
    @TableField(value = "email")
    private String email;
    /**
     * 部门ID
     **/
    @TableField(value = "dept_id")
    private Integer deptId;

    /**
     * 供应商ID
     **/
    @TableField(value = "supplierId")
    private Integer supplierId;

    /**
     * 门店Id
     **/
    @TableField(value = "mdId")
    private Integer mdId;


    /**
     * 仓库ID
     **/
    @TableField(value = "inventoryId")
    private Integer inventoryId;

    /**
     * 性别：0、女 1、男
     **/
    @TableField(value = "sex")
    private int sex;


    //这个不是在表中的
    @TableField(exist = false)
    private List<GrantedAuthority> authorities;

    @TableField(exist = false)
    private Dept dept;

    @TableField(exist = false)
    private String deptName;

    @TableField(exist = false)
    private int deptType;

    /**
     * 所属行业 1餐饮业 2制造业（非表字段，登录时从 enterprise 表回填）
     */
    @TableField(exist = false)
    private Integer enterpriseType;

    //角色
    @TableField(exist = false)
    private List<Role> roles;

    @TableField(exist = false)
    private String roles_str;

    //权限
    @TableField(exist = false)
    private List<Permission> perms;


    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    public void setAuthorities(List<GrantedAuthority> authorities) {
        this.authorities = authorities;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return this.enabled;
    }
}
