package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.common.OrderExecuteState;
import com.lans.scm.common.TaskUrgentLevel;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName pretask
 */
@TableName(value ="pretask")
@Data
public class Pretask {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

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
    @TableField(value = "goodsId")
    private Long goodsId;

    /**
     * 
     */
    @TableField(value = "goodsName")
    private String goodsName;

    @TableField(value = "unit")
    private String unit;

    @TableField(value = "materialTypes")
    private String materialTypes;

    @TableField(value = "sn")
    private boolean sn;


    /**
     * 确认bom的时间
     */
    @TableField(value = "bomSureTime")
    private String bomSureTime;
    /**
     * 执行状态:  未启动;完成中;已完成
     */
    @TableField(value = "executeState")
    private Integer executeState = OrderExecuteState.NOT;

    /**
     * 
     */
    @TableField(value = "count")
    private BigDecimal count;

    @TableField(value = "lyCount")
    private BigDecimal lyCount;


//    @TableField(value = "orderYhIds")
//    private String orderYhIds;
//
//    @TableField(value = "orderItemYhIds")
//    private String orderItemYhIds;


    /**
     * mrp运算次数
     */
    @TableField(value = "mrpCount")
    private int mrpCount;

    /**
     * 采购下推次数
     */
    @TableField(value = "purchasePushedCount")
    private int purchasePushedCount;

    /**
     * 生产下推次数
     */
    @TableField(value = "processPushedCount")
    private int processPushedCount;

    /**
     * 下单人
     */
    @TableField(value = "createBy",fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 预计完成时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd",timezone = "GMT+8")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @TableField(value = "plainTime")
    private Date plainTime;

//    @TableField(value = "plainTime")
//    private String plainTime;

    /**
     * 
     */
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;


    /**
     * 已生产的数量
     */
    @TableField(value = "producedCount")
    private BigDecimal producedCount;

    /**
     * 最终生产入库时----需要转成库存占用量的
     * 是动态递减的----因为入库是可以多次入库的
     */
    @TableField(value = "zyCount")
    private BigDecimal zyCount;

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

    /**
     * 独立需求名称
     */
    @TableField(value = "name")
    private String name;



    @TableField(value = "finalCompletionTime")
    @JsonFormat(pattern = "yyyy-MM-dd",timezone = "GMT+8")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date finalCompletionTime;



    /**
     * 
     */
    @TableField(value = "spec")
    private String spec;

    @TableField(value = "code")
    private String code;

    /**
     * 主生产计划Id
     */
    @TableField(value = "ptmId")
    private Long ptmId;


    @TableField(exist = false)
    private String simpleSpuSpecs;

    /**
     * pretaskmain的code
     */
    @TableField(exist = false)
    private String pcode;



    @TableField(exist = false)
    private List<PretaskbomItem> list_pretask_bomitems;
}