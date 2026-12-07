package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Data;

/**
 * 
 * @TableName role_perm
 */
@TableName(value ="role_perm")
@Data
public class RolePerm implements Serializable {
    /**
     * 角色id
     */
    @TableField(value = "roleId")
    private Integer roleId;

    /**
     * 权限id
     */
    @TableField(value = "permId")
    private Integer permId;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}