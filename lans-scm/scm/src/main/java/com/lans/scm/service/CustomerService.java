package com.lans.scm.service;

import com.lans.scm.bean.Customer;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
* @author lsg
* @description 针对表【customer】的数据库操作Service
* @createDate 2026-01-22 08:32:20
*/
public interface CustomerService extends IService<Customer> {

    List<Customer> queryChildCustomerByParentId(Integer customerId);
}
