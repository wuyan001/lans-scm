package com.lans.scm.service;

import com.lans.scm.bean.SupplierGoodsMd;
import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author HP
* @description 针对表【supplier_goodsprice】的数据库操作Service
* @createDate 2025-01-11 17:35:01
*/
public interface SupplierGoodsMdService extends IService<SupplierGoodsMd> {

    SupplierGoodsMd getSupplierGoodsMd(long supplierGoodsId, int mdId);
}
