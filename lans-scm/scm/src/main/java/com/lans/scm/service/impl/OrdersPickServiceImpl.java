package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.OrdersPick;
import com.lans.scm.service.OrdersPickService;
import com.lans.scm.mapper.OrdersPickMapper;
import org.springframework.stereotype.Service;

/**
 * @author lsg
 * @description 针对表【orders_pick】的数据库操作Service实现
 */
@Service
public class OrdersPickServiceImpl extends ServiceImpl<OrdersPickMapper, OrdersPick>
        implements OrdersPickService {

}
