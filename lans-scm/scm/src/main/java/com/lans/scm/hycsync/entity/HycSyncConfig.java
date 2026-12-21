package com.lans.scm.hycsync.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

@TableName("hyc_sync_config")
@Data
public class HycSyncConfig {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("enterpriseId")
    private Integer enterpriseId;

    @TableField("baseUrl")
    private String baseUrl;

    @TableField("bookId")
    private String bookId;

    @TableField("appKey")
    private String appKey;

    @TableField("appSecretEncrypted")
    private String appSecretEncrypted;

    @TableField("adapterMode")
    private String adapterMode = "REAL";

    @TableField("protocol")
    private String protocol = "HTTPS";

    @TableField("timeoutMs")
    private Integer timeoutMs = 10000;

    @TableField("maxRetries")
    private Integer maxRetries = 3;

    @TableField("enabled")
    private Boolean enabled = Boolean.FALSE;

    @TableField("syncGoods")
    private Boolean syncGoods = Boolean.TRUE;

    @TableField("syncSupplier")
    private Boolean syncSupplier = Boolean.TRUE;

    @TableField("syncWarehouse")
    private Boolean syncWarehouse = Boolean.TRUE;

    @TableField("syncCustomer")
    private Boolean syncCustomer = Boolean.TRUE;

    @TableField("syncSaleOrder")
    private Boolean syncSaleOrder = Boolean.TRUE;

    @TableField("syncSaleOutbound")
    private Boolean syncSaleOutbound = Boolean.TRUE;

    @TableField("masterCron")
    private String masterCron = "0 */30 * * * ?";

    @TableField("orderCron")
    private String orderCron = "0 */5 * * * ?";

    @TableField("outboundCron")
    private String outboundCron = "0 */2 * * * ?";

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("lastGoodsSyncAt")
    private Date lastGoodsSyncAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("lastSupplierSyncAt")
    private Date lastSupplierSyncAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("lastWarehouseSyncAt")
    private Date lastWarehouseSyncAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("lastCustomerSyncAt")
    private Date lastCustomerSyncAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("lastOrderSyncAt")
    private Date lastOrderSyncAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("lastOutboundSyncAt")
    private Date lastOutboundSyncAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "updateTime", fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    @TableField(value = "createBy", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "updateBy", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;
}
