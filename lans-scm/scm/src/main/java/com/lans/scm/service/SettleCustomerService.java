package com.lans.scm.service;

import com.lans.scm.bean.SettleCustomer;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
* @author lsg
* @description 针对表【customer_settle】的数据库操作Service
* @createDate 2026-05-07 09:58:09
*/
public interface SettleCustomerService extends IService<SettleCustomer> {

    public List<SettleCustomer> getSettleByCustomerId(Integer customerId);
}
