package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Customer;
import com.lans.scm.bean.SettleCustomer;
import com.lans.scm.mapper.CustomerMapper;
import com.lans.scm.service.SettleCustomerService;
import com.lans.scm.mapper.CustomerSettleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author lsg
* @description 针对表【customer_settle】的数据库操作Service实现
* @createDate 2026-05-07 09:58:09
*/
@Service
public class SettleCustomerServiceImpl extends ServiceImpl<CustomerSettleMapper, SettleCustomer>
    implements SettleCustomerService {
    @Autowired
    CustomerMapper customerMapper;

    @Override
    public List<SettleCustomer> getSettleByCustomerId(Integer customerId) {
        List<SettleCustomer> list_settle = lambdaQuery().eq(SettleCustomer::getCustomerId, customerId).list();
        for (SettleCustomer settle : list_settle) {
            Customer customer = customerMapper.getById(settle.getSettleCustomerId());
            settle.setSettleCustomerName(customer.getName());
        }
        return list_settle;
    }
}




