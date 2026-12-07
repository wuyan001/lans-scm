package com.lans.scm.service;

import cn.hutool.core.lang.Pair;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.OrderItemSale;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
* @author lsg
* @description 针对表【order_item_sale】的数据库操作Service
* @createDate 2026-01-16 08:38:56
*/
public interface OrderItemSaleService extends IService<OrderItemSale> {
    List<OrderItemSale> listChildCustomerOrdersByItemSales(List<OrderItemSale> listAllItemSales, LambdaQueryWrapper<OrderItemSale> wrapper2);

}
