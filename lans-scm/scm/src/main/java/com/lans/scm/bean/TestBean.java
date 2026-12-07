package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Data;

/**
 * 
 * @TableName test
 */
@TableName(value ="test")
@Data
public class TestBean implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 
     */
    @TableField(value = "finisCount")
    private Integer finisCount;

    /**
     * 
     */
    @TableField(value = "finishTime")
    private String finishTime;

    /**
     * 
     */
    @TableField(value = "totalCount")
    private Integer totalCount;

    /**
     * 
     */
    @TableField(value = "vs")
    private Integer vs;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}