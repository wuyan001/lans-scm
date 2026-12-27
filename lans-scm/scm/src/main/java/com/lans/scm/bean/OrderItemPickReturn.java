package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * 领料退料记录
 *
 * @TableName order_item_pick_return
 */
@TableName(value = "order_item_pick_return")
@Data
public class OrderItemPickReturn implements Serializable {
    /**
     * 退料记录id
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 领料单id
     */
    @TableField(value = "orderId")
    private Long orderId;

    /**
     * 领料详单id
     */
    @TableField(value = "orderItemId")
    private Long orderItemId;

    /**
     * 货品id
     */
    @TableField(value = "goodsId")
    private Integer goodsId;

    /**
     * 货品名称
     */
    @TableField(value = "goodsName")
    private String goodsName;

    /**
     * 货品规格
     */
    @TableField(value = "goodsSpec")
    private String goodsSpec;

    /**
     * 货品编码
     */
    @TableField(value = "goodsCode")
    private String goodsCode;

    /**
     * 订货单位
     */
    @TableField(value = "unit")
    private String unit;

    /**
     * 本次退料数量
     */
    @TableField(value = "count")
    private String count;

    /**
     * 备注
     */
    @TableField(value = "ps")
    private String ps;

    /**
     * 门店id
     */
    @TableField(value = "mdId")
    private Integer mdId;

    /**
     * 企业id
     */
    @TableField(value = "enterpriseId")
    private Integer enterpriseId;

    /**
     * 创建时间
     */
    @TableField(value = "createTime", fill = FieldFill.INSERT)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 创建人
     */
    @TableField(value = "createBy", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
