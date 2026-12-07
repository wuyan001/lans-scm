package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Data;

/**
 * 
 * @TableName user_perm
 */
@TableName(value ="user_perm")
@Data
public class UserPerm implements Serializable {
    /**
     * 用户id
     */
    @TableField(value = "userId")
    private Integer userId;

    /**
     * 权限id
     */
    @TableField(value = "permId")
    private Integer permId;


    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}