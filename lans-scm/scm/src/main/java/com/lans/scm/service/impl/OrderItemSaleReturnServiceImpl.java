package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.OrderItemSaleReturn;
import com.lans.scm.service.OrderItemSaleReturnService;
import com.lans.scm.mapper.OrderItemSaleReturnMapper;
import org.springframework.stereotype.Service;

/**
 * @author lsg
 * @description 针对表【order_item_sale_return】的数据库操作Service实现
 */
@Service
public class OrderItemSaleReturnServiceImpl extends ServiceImpl<OrderItemSaleReturnMapper, OrderItemSaleReturn>
        implements OrderItemSaleReturnService {

}
