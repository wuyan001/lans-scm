package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.common.OrderState;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 领料单
 *
 * @TableName orders_pick
 */
@TableName(value = "orders_pick")
@Data
public class OrdersPick implements Serializable {
    /**
     * 领料单id
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 领料单号
     */
    @TableField(value = "code")
    private String code;

    /**
     * 条目数
     */
    @TableField(value = "count")
    private String count;

    /**
     * 创建时间
     */
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 下单人
     */
    @TableField(value = "createBy", fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 更新时间
     */
    @TableField(value = "updateTime", fill = FieldFill.INSERT_UPDATE)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    /**
     * 下单人id
     */
    @TableField(value = "uid")
    private Integer uid;

    /**
     * 下单部门(档口)id
     */
    @TableField(value = "deptId")
    private Long deptId;

    /**
     * 门店id
     */
    @TableField(value = "mdId")
    private Long mdId;

    /**
     * 下单部门(档口)名称
     */
    @TableField(value = "deptName")
    private String deptName;

    /**
     * 备注
     */
    @TableField(value = "ps")
    private String ps;

    /**
     * 1初始 99已出库
     */
    @TableField(value = "state")
    private int state = OrderState.INIT;

    /**
     * 出库单id
     */
    @TableField(value = "orderChukuId")
    private Long orderChukuId;

    /**
     * 企业id
     */
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    /**
     * 领料单详单
     */
    @TableField(exist = false)
    private List<OrderItemPick> list_items;

    /**
     * 门店
     */
    @TableField(exist = false)
    private String mdName;

    /**
     * 门店地址
     */
    @TableField(exist = false)
    private String address;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
