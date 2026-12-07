package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Data;

/**
 * 
 * @TableName xjsetting
 */
@TableName(value ="xjsetting")
@Data
public class Xjsetting implements Serializable {
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 1:审批者,2:管理者,3:观看者
     */
    @TableField(value = "type")
    private Integer type;

    /**
     * 用户id
     */
    @TableField(value = "uid")
    private Integer uid;

    /**
     * 门店id
     */
    @TableField(value = "mdId")
    private Integer mdId;

    /**
     * 是否是密封报价
     */
    @TableField(value = "mfbj")
    private boolean mfbj;

    /**
     * 用户名称
     */
    @TableField(exist = false)
    private String nickname;


    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}