package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName pd_item
 */
@TableName(value ="pd_item")
@Data
public class PdItem implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;


    /**
     * 仓库详单Id
     */
    @TableField(value = "invenItemId")
    private int invenItemId;


    @TableField(value = "inventoryName")
    private String inventoryName;


    /**
     * 盘点前数量
     */
    @TableField(value = "countPre")
    private String countPre;
    /**
     * 盘点后数量
     */
    @TableField(value = "countPd")
    private String countPd;

    /**
     * 商品名称
     */
    @TableField(value = "goodsName")
    private String goodsName;
    /**
     * 商品规格
     */
    @TableField(value = "goodsSpec")
    private String goodsSpec;
    /**
     * 商品单位
     */
    @TableField(value = "goodsUnit")
    private String goodsUnit;

    /**
     * 盘点人id(只能是店里的人)
     */
    @TableField(value = "pdUid")
    private Integer pdUid;

    /**
     * 盘点人名称
     */
    @TableField(value = "pdUname")
    private String pdUname;


    /**
     * 更新时间
     */
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "updateTime",fill = FieldFill.UPDATE)
    private Date updateTime;

    /**
     * 盘点id
     */
    @TableField(value = "pid")
    private Long pid;

    /**
     * 商品id
     */
    @TableField(value = "goodsId")
    private Long goodsId;

    /**
     * 仓库id
     */
    @TableField(value = "inventoryId")
    private int inventoryId;


    /**
     * 商品价格(加权平均+先进先出)
     */
//    @TableField(value = "lastPrice")
//    private String lastPrice;


    /**
     * 标记:供应商名称
     */
    @TableField(value = "tag")
    private String tag ;

    @TableField(exist = false)
    private boolean  isFirstSubmit = false; //标识这个盘点项是否是第一次提交----在记录流水时使用--同一个动心,盘点多次,流水只记一次




    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}