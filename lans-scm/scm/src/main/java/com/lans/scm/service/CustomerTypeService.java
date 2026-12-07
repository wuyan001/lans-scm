package com.lans.scm.service;

import com.lans.scm.bean.CustomerType;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
* @author lsg
* @description 针对表【customer_type】的数据库操作Service
* @createDate 2026-01-22 08:26:56
*/
public interface CustomerTypeService extends IService<CustomerType> {
    List<Integer> getIdsByParentId(int parentId);

}
