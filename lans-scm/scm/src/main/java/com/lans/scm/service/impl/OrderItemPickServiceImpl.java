package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.OrderItemPick;
import com.lans.scm.service.OrderItemPickService;
import com.lans.scm.mapper.OrderItemPickMapper;
import org.springframework.stereotype.Service;

/**
 * @author lsg
 * @description 针对表【order_item_pick】的数据库操作Service实现
 */
@Service
public class OrderItemPickServiceImpl extends ServiceImpl<OrderItemPickMapper, OrderItemPick>
        implements OrderItemPickService {

}
