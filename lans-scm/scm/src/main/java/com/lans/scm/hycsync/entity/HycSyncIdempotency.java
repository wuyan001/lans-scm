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

    /** Confirmed HYC voucher number only; never the LANS outbound code. */
    @TableField("hycBillNo")
    private String hycBillNo;

    /** SHA-256 of the effective payload. Claim ownership lives in {@link #claimToken}, not here. */
    @TableField("payloadHash")
    private String payloadHash;

    /** PROCESSING / SENDING / SUCCESS / FAILED / VERIFY_REQUIRED / SKIPPED */
    @TableField("status")
    private String status;

    @TableField("retryCount")
    private Integer retryCount = 0;

    @TableField("lastError")
    private String lastError;

    /** Opaque claim token of the worker that owns a PROCESSING/SENDING row. */
    @TableField("claimToken")
    private String claimToken;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("claimUntil")
    private Date claimUntil;

    /** Frozen official request JSON (first send only, never rewritten). Business-sensitive. */
    @TableField("requestPayload")
    private String requestPayload;

    /** Official {@code data.id} returned by the add (or by the compensation query). */
    @TableField("hycBillId")
    private String hycBillId;

    @TableField("targetBookId")
    private String targetBookId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("sentAt")
    private Date sentAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("verifiedAt")
    private Date verifiedAt;

    @TableField("verifiedBy")
    private String verifiedBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "updateTime", fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;
}
