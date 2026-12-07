package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Dept;
import com.lans.scm.bean.SupplierShops;
import com.lans.scm.json.mobile.SupplierGoodsShopBean;
import com.lans.scm.service.SupplierShopsService;
import com.lans.scm.mapper.SupplierShopsMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author HP
* @description 针对表【supplier_shops】的数据库操作Service实现
* @createDate 2024-04-01 21:37:24
*/
@Service
public class SupplierShopsServiceImpl extends ServiceImpl<SupplierShopsMapper, SupplierShops>
    implements SupplierShopsService{
    @Autowired
    SupplierShopsMapper supplierShopsMapper;


    @Override
    public List<Dept> list_shops(int supplierId) {
     List<Dept> list =    supplierShopsMapper.list_shops(supplierId);
        return list;
    }

    @Override
    public List<SupplierGoodsShopBean> list_shops_pojo(int supplierId) {
        List<SupplierGoodsShopBean> list =    supplierShopsMapper.list_shops_pojo(supplierId);
        return list;
    }
}




