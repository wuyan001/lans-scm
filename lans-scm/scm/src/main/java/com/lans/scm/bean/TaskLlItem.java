package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.util.List;

import com.lans.scm.common.GoodsSourceType;
import lombok.Data;

/**
 *
 * @TableName task_ll_item
 */
@TableName(value = "task_ll_item")
@Data
public class TaskLlItem {
    /**
     *
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     *
     */
    @TableField(value = "goodsName")
    private String goodsName;

    /**
     *
     */
    @TableField(value = "unit")
    private String unit;

    /**
     *
     */
    @TableField(value = "spec")
    private String spec;

    /**
     *
     */
    @TableField(value = "goodsId")
    private Integer goodsId;

    @TableField(value = "tid")
    private Long tid;

    /**
     *
     */
    @TableField(value = "ptmId")
    private Long ptmId;

    /**
     *
     */
    @TableField(value = "ptId")
    private Long ptId;

    @TableField(value = "sn")
    private boolean sn;

    /**
     *
     */
    @TableField(value = "ptiId")
    private Long ptiId;


    /**
     * 是否有子节点,是否是部件
     */
    @TableField(value = "hasNodes")
    private boolean hasNodes;

    /**
     * 总数量
     */
    @TableField(value = "count")
    private BigDecimal count;

    /**
     * 需要从仓库出的总数量
     */
    @TableField(value = "needInvOutCount")
    private BigDecimal needInvOutCount;
    /**
     * 从仓库中已经出去的数量
     */
    @TableField(value = "finishLlCount")
    private BigDecimal finishLlCount = new BigDecimal("0");

    /**
     * 需要报工的总数量
     */
    @TableField(value = "needSubmitCount")
    private BigDecimal needSubmitCount;
    /**
     * 已经从报工中出去的数量
     */
    @TableField(value = "finishLlSubCount")
    private BigDecimal finishLlSubCount = new BigDecimal("0");



    /**
     * 最初设置的需要领用的数量---需要从仓库中出---最初的
     */
//    @TableField(value = "lyCount")
//    private BigDecimal lyCount;

    /**
     * 比例因子---与原始任务的比例因子
     * 领料数量 / 原始数量
     */
    @TableField(value = "pickRatio")
    private BigDecimal pickRatio = BigDecimal.valueOf(1L);



    /**
     * 关联的领料单的id
     */
    @TableField(value = "pid")
    private Long pid;

    @TableField(value = "sourceType")
    private Integer sourceType = GoodsSourceType.WAREHOUSE;

    /**
     *
     */
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

//    @TableField(exist = false)
//    private BigDecimal plainPickCount;

    @TableField(exist = false)
    private int inventoryItemId;
    @TableField(exist = false)
    private BigDecimal inventoryCount;
    @TableField(exist = false)
    private BigDecimal inventoryCount_available;
    @TableField(exist = false)
    private String inventoryName;
    @TableField(exist = false)
    private int inventoryId;






    @TableField(exist = false)
    private BigDecimal submitCanUseCount;

    @TableField(exist = false)
    private BigDecimal requireCount; //需求数量---也就是出库量---但是部件不是
    @TableField(exist = false)
    private BigDecimal inventoryPickOutCount = new BigDecimal("0"); //仓库领取量
    @TableField(exist = false)
    private BigDecimal submitPickOutCount = new BigDecimal("0"); //报工领取量

    @TableField(exist = false)
    private List<Long> list_serial_product_ids;
}