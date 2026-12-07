package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.CustomerType;
import com.lans.scm.service.CustomerTypeService;
import com.lans.scm.mapper.CustomerTypeMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author lsg
* @description 针对表【customer_type】的数据库操作Service实现
* @createDate 2026-01-22 08:26:56
*/
@Service
public class CustomerTypeServiceImpl extends ServiceImpl<CustomerTypeMapper, CustomerType>
    implements CustomerTypeService{

    @Autowired
    CustomerTypeMapper customerTypeMapper;
    @Override
    public List<Integer> getIdsByParentId(int parentId) {
        return customerTypeMapper.getIdsByParentId(parentId);

    }
}




