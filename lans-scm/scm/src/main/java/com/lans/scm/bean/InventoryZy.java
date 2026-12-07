package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.math.BigDecimal;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 
 * @TableName inventory_zy
 */
@TableName(value ="inventory_zy")
@Data
public class InventoryZy {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "count")
    private BigDecimal count;

    @TableField(value = "ptIds")
    private String ptIds;

    @TableField(value = "ptmIds")
    private String ptmIds;

    /**
     * 
     */
    /** 创建时间 **/
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    @TableField(value = "createTime",fill = FieldFill.INSERT)
    private Date createTime;

    @TableField(value = "saleItemIds")
    private String saleItemIds;

//    @TableField(value = "yhItemIds")
//    private String yhItemIds;






    @TableField(value = "goodsId")
    private Integer goodsId;

    @TableField(value = "enterpriseId")
    private Integer enterpriseId;
}