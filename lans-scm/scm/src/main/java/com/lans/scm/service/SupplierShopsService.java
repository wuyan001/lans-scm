package com.lans.scm.service;

import com.lans.scm.bean.Dept;
import com.lans.scm.bean.SupplierShops;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lans.scm.json.mobile.SupplierGoodsShopBean;

import java.util.List;

/**
* @author HP
* @description 针对表【supplier_shops】的数据库操作Service
* @createDate 2024-04-01 21:37:24
*/
public interface SupplierShopsService extends IService<SupplierShops> {

    public List<Dept> list_shops(int supplierId);
    public List<SupplierGoodsShopBean> list_shops_pojo(int supplierId);

}
