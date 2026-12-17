package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.OrderItemExchange;
import com.lans.scm.service.OrderItemExchangeService;
import com.lans.scm.mapper.OrderItemExchangeMapper;
import org.springframework.stereotype.Service;

/**
 * @author lsg
 * @description 针对表【order_item_exchange】的数据库操作Service实现
 */
@Service
public class OrderItemExchangeServiceImpl extends ServiceImpl<OrderItemExchangeMapper, OrderItemExchange>
        implements OrderItemExchangeService {

}
