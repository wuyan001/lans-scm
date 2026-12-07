package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Customer;
import com.lans.scm.service.CustomerService;
import com.lans.scm.mapper.CustomerMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author lsg
* @description 针对表【customer】的数据库操作Service实现
* @createDate 2026-01-22 08:32:20
*/
@Service
public class CustomerServiceImpl extends ServiceImpl<CustomerMapper, Customer>
    implements CustomerService{

    @Autowired
    CustomerMapper customerMapper;
    @Override
    public List<Customer> queryChildCustomerByParentId(Integer customerId) {
        return customerMapper.queryChildCustomerByParentId(customerId);
    }
}




