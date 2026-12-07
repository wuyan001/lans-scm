package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 
 * @TableName customer_settle
 */
@TableName(value ="customer_settle")
@Data
public class SettleCustomer {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 
     */
    @TableField(value = "customerId")
    private Integer customerId;

    /**
     * 
     */
    @TableField(value = "settleCustomerId")
    private Integer settleCustomerId;





    @TableField(exist = false)
    private String settleCustomerName;

}