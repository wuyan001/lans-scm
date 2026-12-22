package com.lans.scm.hycsync.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

/**
 * Authorization state of one LANS tenant against Chanjet (Token security level "high").
 * Every ticket and token column holds {@link com.lans.scm.hycsync.crypto.HycSecretCipher}
 * ciphertext ({@code enc:v1:}); plaintext never reaches the database.
 */
@TableName("hyc_auth_state")
@Data
public class HycAuthState {
    @TableId(value = "enterpriseId", type = IdType.INPUT)
    private Integer enterpriseId;

    @TableField("appKey")
    private String appKey;

    @TableField("credentialVersion")
    private Long credentialVersion;

    @TableField("orgId")
    private String orgId;

    @TableField("userId")
    private String userId;

    @TableField("appTicketEncrypted")
    private String appTicketEncrypted;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("ticketAt")
    private Date ticketAt;

    @TableField("ticketMessageId")
    private String ticketMessageId;

    @TableField("accessTokenEncrypted")
    private String accessTokenEncrypted;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("accessUntil")
    private Date accessUntil;

    @TableField("refreshTokenEncrypted")
    private String refreshTokenEncrypted;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("refreshUntil")
    private Date refreshUntil;

    @TableField("tokenVersion")
    private Long tokenVersion = 0L;

    @TableField("lockOwner")
    private String lockOwner;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("lockUntil")
    private Date lockUntil;

    @TableField("lastErrorCode")
    private String lastErrorCode;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("lastErrorAt")
    private Date lastErrorAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "updateTime", fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;
}
