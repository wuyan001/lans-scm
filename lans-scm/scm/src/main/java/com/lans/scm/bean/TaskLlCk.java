package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.math.BigDecimal;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName task_ll_ck
 */
@TableName(value ="task_ll_ck")
@Data
public class TaskLlCk {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "createBy",fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 
     */
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 关联验收单id
     */
    @TableField(value = "tid")
    private Long tid;

    @TableField(value = "orderItemSaleIds")
    private String orderItemSaleIds;

    @TableField(value = "orderSaleIds")
    private String orderSaleIds;

    /**
     * 主任务id
     */
    @TableField(value = "ptmId")
    private Long ptmId;

    /**
     * pretaskId
     */
    @TableField(value = "ptId")
    private Long ptId;



    /**
     * 
     */
    @TableField(value = "code")
    private String code;

    /**
     * 出库齐套量
     */
    @TableField(value = "matchCount")
    private BigDecimal matchCount;
}