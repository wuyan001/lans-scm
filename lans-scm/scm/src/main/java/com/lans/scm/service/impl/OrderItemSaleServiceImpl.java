package com.lans.scm.service.impl;

import cn.hutool.core.lang.Pair;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.*;
import com.lans.scm.common.MaterialTypes;
import com.lans.scm.common.PurchaseType;
import com.lans.scm.mapper.CustomerMapper;
import com.lans.scm.service.*;
import com.lans.scm.mapper.OrderItemSaleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
* @author lsg
* @description 针对表【order_item_sale】的数据库操作Service实现
* @createDate 2026-01-16 08:38:56
*/
@Service
public class OrderItemSaleServiceImpl extends ServiceImpl<OrderItemSaleMapper, OrderItemSale>
    implements OrderItemSaleService{
    @Autowired
    CustomerMapper customerMapper;
    @Override
    public List<OrderItemSale> listChildCustomerOrdersByItemSales(List<OrderItemSale> listAllItemSales, LambdaQueryWrapper<OrderItemSale> wrapper2) {
        //1.获取customer
        List<Integer> list_customerId = listAllItemSales.stream().map(OrderItemSale::getCustomerId).distinct().toList();
        ArrayList<Customer> list_all_child_customers = new ArrayList<>();
        for (Integer customerId : list_customerId) {
            //查询他的下级的下级
            List<Customer> list_child_customer =  customerMapper.queryChildCustomerByParentId(customerId);
            list_all_child_customers.addAll(list_child_customer);
        }
        List<Integer> list_all_child_customerIds = list_all_child_customers.stream().map(Customer::getId).distinct().toList();
        if (!list_all_child_customerIds.isEmpty()){
            wrapper2.in(OrderItemSale::getCustomerId,list_all_child_customerIds);
            List<OrderItemSale> list_all_child_orders = list(wrapper2);
            //需要校验下是否有重复的
            listAllItemSales.addAll(list_all_child_orders);

            // 根据 id 去重（保留最后一个出现的对象）
            listAllItemSales = listAllItemSales.stream()
                    .collect(Collectors.toMap(
                            OrderItemSale::getId,  // 键：id
                            order -> order,      // 值：对象本身
                            (existing, replacement) -> replacement // 如果 id 重复，保留后者
                    ))
                    .values()
                    .stream()
                    .toList();
        }
        return listAllItemSales;
    }
}




