package com.lans.scm.hycsync.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

@TableName("hyc_sync_idempotency")
@Data
public class HycSyncIdempotency {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("enterpriseId")
    private Integer enterpriseId;

    @TableField("bizType")
    private String bizType;

    @TableField("externalKey")
    private String externalKey;

    @TableField("lansId")
    private Long lansId;

    @TableField("hycBillNo")
    private String hycBillNo;

    @TableField("payloadHash")
    private String payloadHash;

    @TableField("status")
    private String status;

    @TableField("retryCount")
    private Integer retryCount = 0;

    @TableField("lastError")
    private String lastError;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "updateTime", fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;
}
