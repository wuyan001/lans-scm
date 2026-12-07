package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.common.TaskUrgentLevel;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;
import org.w3c.dom.stylesheets.LinkStyle;

/**
 * 
 * @TableName pretaskmain
 */
@TableName(value ="pretaskmain")
@Data
public class Pretaskmain {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "name")
    private String name;

    /**
     * 
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    /**
     * 
     */
    @TableField(value = "createBy",fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 任务紧急程度---
     * 0:普通
     * 1:紧急
     * 2:特急
     */
    @TableField(value = "urgentLevel")
    private int urgentLevel = TaskUrgentLevel.normal;


    /**
     * 关联的销售出库详单id
     */
    @TableField(value = "orderItemSaleIds")
    private String orderItemSaleIds;

    @TableField(value = "orderSaleIds")
    private String orderSaleIds;


    @TableField(value = "pretaskIds")
    private String pretaskIds;

    /**
     * 
     */
    @TableField(value = "ps")
    private String ps;
    @TableField(value = "code")
    private String code;

    /**
     * pretask中zyCount转过来的
     * 销售mrp计算----转到pretask上的zyCount---然后这里合并
     * 这里是动态的---和pretask中的zyCount一样----当生产入库时,会转成库存占用量---然后这里进行扣减
     */
    @TableField(value = "count")
    private BigDecimal count;

    @TableField(value = "enterpriseId")
    private Integer enterpriseId;



    @TableField(exist = false)
    private List<Pretask> list_pretasks;
}