package com.lans.scm.service;

import com.lans.scm.bean.Order;
import com.lans.scm.bean.OrderRuku;
import com.baomidou.mybatisplus.extension.service.IService;
import org.springframework.transaction.annotation.Transactional;

/**
* @author HP
* @description 针对表【ordersruku】的数据库操作Service
* @createDate 2025-01-08 09:35:02
*/
public interface OrderRukuService extends IService<OrderRuku> {

    @Transactional
    OrderRuku  saveMdYsRukuOrder(Order order);
    @Transactional
    void savePszxYsRukuOrder(Order order);
}
