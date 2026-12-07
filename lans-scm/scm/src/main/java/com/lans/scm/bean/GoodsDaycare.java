package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Data;

/**
 * 
 * 和总部清单不一样的 + 新增是true的
 * 和清单一样的,就删除掉没有了
 * 和清单不一样的,就在这张表中了
 */
@TableName(value ="goods_daycare")
@Data
public class GoodsDaycare implements Serializable {
    /**
     * 
     */
    @TableField(value = "goodsId")
    private Integer goodsId;

    /**
     * 门店Id
     */
    @TableField(value = "deptId")
    private Integer deptId;

    /**
     * 门店Id
     */
    @TableField(value = "daycare")
    private boolean daycare;


    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}