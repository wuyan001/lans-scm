package com.lans.scm.json.mobile;


import com.lans.scm.bean.SupplierGoods;
import lombok.Data;

/**
 * 虽然是继承---但是在sql语句查询中--结果是无法直接赋值给SupplierGoodsShopBean的
 * 所以suppliergoods的字段与suppliershope的字段还是需要都有
 */
@Data
public class SupplierGoodsShopBean extends SupplierGoods {
//public class SupplierGoodsShopBean {
    private long shopid;
    private long supplierGoodsId;
//    private  double goodsPriceDb;
    private String goodsPrice;
    private String excludeMdIds;
    private int goodsSource;
    private  int supplierid;
    private  long goodsid;
}
