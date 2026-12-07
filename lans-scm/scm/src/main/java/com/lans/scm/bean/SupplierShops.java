package com.lans.scm.bean;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Data;

/**
 * 
 * @TableName supplier_shops
 */
@TableName(value ="supplier_shops")
@Data
public class SupplierShops implements Serializable {
    /**
     * 
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 
     */
    @TableField(value = "shopid")
    private int shopid;



    /**
     * 
     */
    @TableField(value = "supplierid")
    private Integer supplierid;

    public SupplierShops() {
    }
    public SupplierShops(int shopid, Integer supplierid) {
        this.shopid = shopid;
        this.supplierid = supplierid;
    }

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}