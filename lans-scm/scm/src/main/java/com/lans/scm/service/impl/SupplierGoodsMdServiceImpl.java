package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.SupplierGoodsMd;
import com.lans.scm.service.SupplierGoodsMdService;
import com.lans.scm.mapper.SupplierGoodsMdMapper;
import org.springframework.stereotype.Service;

/**
* @author HP
* @description 针对表【supplier_goodsprice】的数据库操作Service实现
* @createDate 2025-01-11 17:35:01
*/
@Service
public class SupplierGoodsMdServiceImpl extends ServiceImpl<SupplierGoodsMdMapper, SupplierGoodsMd>
    implements SupplierGoodsMdService {

    @Override
    public SupplierGoodsMd getSupplierGoodsMd(long supplierGoodsId, int mdId) {
        SupplierGoodsMd supplierGoodsMd = getOneOpt(new LambdaQueryWrapper<SupplierGoodsMd>()
                .eq(SupplierGoodsMd::getSupplierGoodsId, supplierGoodsId)
                .eq(SupplierGoodsMd::getMdId, mdId)).orElse(null);
        return supplierGoodsMd;
    }
}




