package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.OrdersPayment;
import com.lans.scm.mapper.OrdersPaymentMapper;
import com.lans.scm.service.OrdersPaymentService;
import org.springframework.stereotype.Service;

/**
 * @author lsg
 * @description 针对表【orders_payment】的数据库操作Service实现
 */
@Service
public class OrdersPaymentServiceImpl extends ServiceImpl<OrdersPaymentMapper, OrdersPayment>
        implements OrdersPaymentService {

}
