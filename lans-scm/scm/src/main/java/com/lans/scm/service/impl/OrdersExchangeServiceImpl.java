package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.OrdersExchange;
import com.lans.scm.service.OrdersExchangeService;
import com.lans.scm.mapper.OrdersExchangeMapper;
import org.springframework.stereotype.Service;

/**
 * @author lsg
 * @description 针对表【orders_exchange】的数据库操作Service实现
 */
@Service
public class OrdersExchangeServiceImpl extends ServiceImpl<OrdersExchangeMapper, OrdersExchange>
        implements OrdersExchangeService {

}
