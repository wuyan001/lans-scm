package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.List;

/**
 * 
 * @TableName goods_bom_replace
 */
@TableName(value ="goods_bom_replace")
@Data
public class GoodsBomReplace {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 部件的goodsId----模拟传感器---这个是部件的id
     */
    @TableField(value = "goodsBomId")
    private Integer goodsBomId;

    /**
     * 对应着bomItem的id---
     */
    @TableField(value = "bomItemId")
    private Long bomItemId;

    /**
     * 默认物料
     * 原始物料---比如是菱形孔200kg天航--传感器---具体物料
     */
    @TableField(value = "goods1Id")
    private Integer goods1Id;

    /**
     * 可替换为的物料
     * 可替换为的物料----比如是菱形孔300kg天航--传感器---可替换为的物料
     */
    @TableField(value = "goods2Id")
    private Integer goods2Id;



}