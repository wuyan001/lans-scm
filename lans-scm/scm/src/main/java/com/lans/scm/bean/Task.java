package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lans.scm.common.TaskStatus;
import com.lans.scm.common.TaskUrgentLevel;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName task
 */
@TableName(value ="task")
@Data
public class Task {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "code")
    private String code;

    /**
     * 创建人
     */
    @TableField(value = "createBy", fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 加工者
     */
    @TableField(value = "workBy")
    private String workBy;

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
     * 
     */
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;


    /**
     * 工单状态:
     * 0:未开始
     * 1:生产中
     * 2:已挂起
     * 3:已完成
     */
    @TableField(value = "status")
    private int status = TaskStatus.notstart;
    /**
     * 下推给工人的时间
     */
    @TableField(value = "pushDownTime")
    private String pushDownTime;



    /**
     * 预计完成时间
     */
    @TableField(value = "plainTime")
    private String plainTime;



    /**
     * 
     */
    @TableField(value = "pretaskPlainTime")
    private String pretaskPlainTime;




    @TableField(value = "bomLevel")
    private int bomLevel;

//    /**
//     * 仓库
//     */
//    @TableField(value = "inventoryId")
//    private Integer inventoryId;
//
//    /**
//     *
//     */
//    @TableField(value = "inventoryName")
//    private String inventoryName;

    /**
     * 任务总量
     */
    @TableField(value = "taskTotalCount")
    private BigDecimal taskTotalCount;

    /**
     * 任务量
     */
    @TableField(value = "taskCount")
    private BigDecimal taskCount;

    /**
     * 领料出库的齐套量
     */
    @TableField(value = "pickedCount")
    private BigDecimal pickedCount;

    @TableField(value = "orderItemSaleIds")
    private String orderItemSaleIds;

    @TableField(value = "orderSaleIds")
    private String orderSaleIds;

    /**
     * 生产入库的数量
     */
    @TableField(value = "inboundCount")
    private BigDecimal inboundCount;



    /**
     * 领用量
     */
    @TableField(value = "lyCount")
    private BigDecimal lyCount;

    /**
     * 已生产数量(已报工数量)
     */
    @TableField(value = "producedCount")
    private BigDecimal producedCount;



    /**
     * 主任务id
     */
    @TableField(value = "ptmId")
    private Long ptmId;

    /**
     * 是否是成品---不是中间的部件
     */
    @TableField(value = "isProduct")
    private boolean isProduct;

    /**
     * pretaskId
     */
    @TableField(value = "ptId")
    private Long ptId;


    /**
     * pretaskitem的id
     */
    @TableField(value = "ptiId")
    private Long ptiId;

    @TableField(value = "workHour")
    private BigDecimal workHour;


    /**
     * 
     */
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;








    /**
     * 最终任务---需要入库的数量
     */
    @TableField(value = "totalNeedInboundCount")
    private BigDecimal totalNeedInboundCount;


    /**
     * 已经报工了---除去入库的,再除去上级部件领用时扣减的---剩余的就是
     */
    @TableField(value = "canuseCount")
    private BigDecimal canuseCount;



    /**
     * 任务紧急程度---
     * 0:普通
     * 1:紧急
     * 2:特急
     */
    @TableField(value = "urgentLevel")
    private int urgentLevel = TaskUrgentLevel.normal;


    /**
     * 加工车间名称
     */
    @TableField(value = "workDeptName")
    private String workDeptName;
    @TableField(value = "workDeptId")
    private Integer workDeptId;
    /**
     * 加工人员名称
     */
    @TableField(value = "workerName")
    private String workerName;
    @TableField(value = "workerUid")
    private Integer workerUid;


    /**
     * 
     */
    @TableField(value = "spec")
    private String spec;

    @TableField(exist = false)
    private String projectName;//构建header时候使用
    @TableField(exist = false)
    private String statusName;
    @TableField(exist = false)
    private String createTimeMd;//构建header时候使用---只要月和日
    @TableField(exist = false)
    private String zhaiyao;//构建header时候使用
    @TableField(exist = false)
    private BigDecimal total_workHour;//构建header时候使用
    @TableField(exist = false)
    private BigDecimal total_usedWorkHour;//构建header时候使用
    @TableField(exist = false)
    private String total_usedWorkHour_str;
    @TableField(exist = false)
    private BigDecimal countUnFinished;//未完成量
    @TableField(exist = false)
    private BigDecimal progress;//构建header时候使用
    @TableField(exist = false)
    private List<Task> list_tasks;//构建header时候使用

    @TableField(exist = false)
    private List<TaskDetail> list_records;
    @TableField(exist = false)
    private  BigDecimal plainLlCount;//计划领料量
    @TableField(exist = false)
    private  BigDecimal notPickCount;//未领用量
    //还未入库的数量 = 总的需要入库的数量 - 已入库数量
    //还未入库的数量 与 已经报工的数量(已经报工并且可以使用的)进行比较-----得出可以入库的数量
    @TableField(exist = false)
    private  BigDecimal canInboundCount;//可以入库的数量

    @TableField(exist = false)
    private  BigDecimal currInboundCount;//当前确定入库数量


    @TableField(exist = false)
    private Integer inventoryId; //给入库单使用

    @TableField(exist = false)
    private String inventoryName; //给入库单使用

    @TableField(exist = false)
    private List<TaskSerialProduct> list_serialcodes; //任务的序列号

    @TableField(exist = false)
    private List<TaskLlItem> list_ll_items; //领料详单
}