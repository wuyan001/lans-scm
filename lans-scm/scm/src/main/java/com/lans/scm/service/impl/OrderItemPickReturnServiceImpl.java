package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.OrderItemPickReturn;
import com.lans.scm.service.OrderItemPickReturnService;
import com.lans.scm.mapper.OrderItemPickReturnMapper;
import org.springframework.stereotype.Service;

/**
 * @author lsg
 * @description 针对表【order_item_pick_return】的数据库操作Service实现
 */
@Service
public class OrderItemPickReturnServiceImpl extends ServiceImpl<OrderItemPickReturnMapper, OrderItemPickReturn>
        implements OrderItemPickReturnService {

}
