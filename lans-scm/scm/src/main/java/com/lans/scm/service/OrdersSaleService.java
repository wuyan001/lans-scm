package com.lans.scm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.OrderItemSale;
import com.lans.scm.bean.OrdersSale;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
* @author lsg
* @description 针对表【orders_sale】的数据库操作Service
* @createDate 2026-01-15 18:04:15
*/
public interface OrdersSaleService extends IService<OrdersSale> {


    List<OrdersSale> listChildCustomerOrdersByOrderSales(List<OrdersSale> listAllOrderSales, LambdaQueryWrapper<OrdersSale> wrapper2);
}
