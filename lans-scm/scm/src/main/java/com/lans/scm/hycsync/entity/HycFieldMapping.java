package com.lans.scm.hycsync.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

@TableName("hyc_field_mapping")
@Data
public class HycFieldMapping {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("enterpriseId")
    private Integer enterpriseId;

    @TableField("mappingType")
    private String mappingType;

    @TableField("hycKey")
    private String hycKey;

    @TableField("lansValue")
    private String lansValue;

    @TableField("lansLabel")
    private String lansLabel;

    @TableField("isDefault")
    private Boolean isDefault = Boolean.FALSE;

    @TableField("enabled")
    private Boolean enabled = Boolean.TRUE;

    @TableField("remark")
    private String remark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "updateTime", fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;
}
