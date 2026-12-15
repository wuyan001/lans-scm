package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.common.LendOrderState;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 借出单
 *
 * @TableName orders_lend
 */
@TableName(value = "orders_lend")
@Data
public class LendOrder implements Serializable {
    /**
     * 借出单id
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 借出单号
     */
    @TableField(value = "code")
    private String code;

    /**
     * 客户id---借给谁了
     */
    @TableField(value = "customerId")
    private Integer customerId;

    /**
     * 客户名称
     */
    @TableField(value = "customerName")
    private String customerName;

    /**
     * 联系人
     */
    @TableField(value = "linkman")
    private String linkman;

    /**
     * 联系电话
     */
    @TableField(value = "linkphone")
    private String linkphone;

    /**
     * 预计归还时间
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "expectedReturnTime")
    private Date expectedReturnTime;

    /**
     * 归还时间---未归还为空
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "returnTime")
    private Date returnTime;

    /**
     * 借出数量合计
     */
    @TableField(value = "count")
    private BigDecimal count;

    /**
     * 借出金额合计
     */
    @TableField(value = "sum")
    private BigDecimal sum;

    /**
     * 0:未归还 1:已归还
     */
    @TableField(value = "state")
    private Integer state = LendOrderState.NOT_RETURN;

    /**
     * 借出备注
     */
    @TableField(value = "ps")
    private String ps;

    /**
     * 归还备注---与借出备注 ps 区分开
     */
    @TableField(value = "returnPs")
    private String returnPs;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    private Date createTime;

    @TableField(value = "createBy", fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 企业id
     */
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    /**
     * 借出详单
     */
    @TableField(exist = false)
    private List<LendOrderItem> list_items;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
