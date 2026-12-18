package com.lans.scm.hycsync.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

@TableName("hyc_sync_log")
@Data
public class HycSyncLog {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("enterpriseId")
    private Integer enterpriseId;

    @TableField("syncType")
    private String syncType;

    @TableField("direction")
    private String direction;

    @TableField("bizKey")
    private String bizKey;

    @TableField("status")
    private String status;

    @TableField("retryCount")
    private Integer retryCount = 0;

    @TableField("requestPayload")
    private String requestPayload;

    @TableField("responsePayload")
    private String responsePayload;

    @TableField("errorMessage")
    private String errorMessage;

    @TableField("durationMs")
    private Long durationMs = 0L;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    private Date createTime;
}
