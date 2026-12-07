package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.SupplierTypes;
import com.lans.scm.service.SupplierTypeService;
import com.lans.scm.mapper.SupplierTypeMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author HP
* @description 针对表【supplier_type】的数据库操作Service实现
* @createDate 2025-01-17 17:36:24
*/
@Service
public class SupplierTypeServiceImpl extends ServiceImpl<SupplierTypeMapper, SupplierTypes>
    implements SupplierTypeService{
    @Autowired
    SupplierTypeMapper supplierTypeMapper;

    @Override
    public List<Integer> getIdsByParentId(int parentId) {
        return supplierTypeMapper.getIdsByParentId(parentId);
    }
}




