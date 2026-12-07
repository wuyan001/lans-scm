package com.lans.scm.service;

import com.lans.scm.bean.SupplierTypes;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
* @author HP
* @description 针对表【supplier_type】的数据库操作Service
* @createDate 2025-01-17 17:36:24
*/
public interface SupplierTypeService extends IService<SupplierTypes> {
    List<Integer> getIdsByParentId(int parentId);

}
