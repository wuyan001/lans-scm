package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.OrdersPaymentColl;
import com.lans.scm.mapper.OrdersPaymentCollMapper;
import com.lans.scm.service.OrdersPaymentCollService;
import org.springframework.stereotype.Service;

/**
 * @author lsg
 * @description 针对表【orders_payment_coll】的数据库操作Service实现
 */
@Service
public class OrdersPaymentCollServiceImpl extends ServiceImpl<OrdersPaymentCollMapper, OrdersPaymentColl>
        implements OrdersPaymentCollService {

}
