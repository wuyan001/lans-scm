package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 菜单
 * @TableName menu
 */
@TableName(value ="menu",autoResultMap = true)
@Data
public class Menu implements Serializable {
    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 更新时间
     */
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "updateTime",fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    /**
     * 菜单名称
     */
    @TableField(value = "name")
    private String name;

    /**
     * 菜单地址
     */
    @TableField(value = "path")
    private String path;

    /**
     * 组件名:如果不填,默认就是菜单路径,从前端src目录开始计算,例如:src/views/ads/index.vue
     */
    @TableField(value = "component")
    private String component;

    /**
     * 标题
     */
    @TableField(value = "title")
    private String title;

    /**
     * 类型：0、目录 1、菜单 2、接口
     */
    @TableField(value = "type")
    private int type;

    /**
     * 图标
     */
    @TableField(value = "icon")
    private String icon;

    /**
     * 链接
     */
    @TableField(value = "showLink")
    private Boolean showLink;

    /**
     * 排序:值越小越靠前
     */
    @TableField(value = "`rank`")
    private Integer rank;

    /**
     * 删除状态：1、已删除 0、未删除
     */
    @TableField(value = "deleteStatus")
    private Integer deleteStatus;

    /**
     * 父菜单
     */
    @TableField(value = "parent_id")
    private Integer parentId;

    /**
     * 激活菜单项
     */
    @TableField(value = "activePath")
    private String activePath;

    @TableField(value = "ps")
    private String ps;

    /**
     * 是否缓存
     */
    @TableField(value = "keepAlive")
    private boolean keepAlive;

    /**
     * 更新者
     */
    @TableField(value = "update_by",fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /** 父菜单 **/
    @TableField(exist = false)
    private Menu parent;

    @TableField(exist = false)
    private List<Role> roles;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}