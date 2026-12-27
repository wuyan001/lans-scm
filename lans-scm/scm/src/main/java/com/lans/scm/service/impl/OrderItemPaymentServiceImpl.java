package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.OrderItemPayment;
import com.lans.scm.mapper.OrderItemPaymentMapper;
import com.lans.scm.service.OrderItemPaymentService;
import org.springframework.stereotype.Service;

/**
 * @author lsg
 * @description 针对表【order_item_payment】的数据库操作Service实现
 */
@Service
public class OrderItemPaymentServiceImpl extends ServiceImpl<OrderItemPaymentMapper, OrderItemPayment>
        implements OrderItemPaymentService {

}
