package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Customer;
import com.lans.scm.bean.OrderItemSale;
import com.lans.scm.bean.OrdersSale;
import com.lans.scm.mapper.CustomerMapper;
import com.lans.scm.service.OrdersSaleService;
import com.lans.scm.mapper.OrdersSaleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author lsg
 * @description 针对表【orders_sale】的数据库操作Service实现
 * @createDate 2026-01-15 18:04:15
 */
@Service
public class OrdersSaleServiceImpl extends ServiceImpl<OrdersSaleMapper, OrdersSale>
        implements OrdersSaleService {
    @Autowired
    CustomerMapper customerMapper;

    @Override
    public List<OrdersSale> listChildCustomerOrdersByOrderSales(List<OrdersSale> listAllOrderSales, LambdaQueryWrapper<OrdersSale> wrapper2) {

        List<Integer> list_customerId = listAllOrderSales.stream().map(OrdersSale::getCustomerId).distinct().toList();
        //依据上下级查询其余订单--递归进行查询

        ArrayList<Customer> list_all_child_customers = new ArrayList<>();
        for (Integer customerId : list_customerId) {
            //查询他的下级的下级
            List<Customer> list_child_customer =  customerMapper.queryChildCustomerByParentId(customerId);
            list_all_child_customers.addAll(list_child_customer);

        }
        List<Integer> list_all_child_customerIds = list_all_child_customers.stream().map(Customer::getId).distinct().toList();
        if (!list_all_child_customerIds.isEmpty()){
            wrapper2.in(OrdersSale::getCustomerId,list_all_child_customerIds);
            List<OrdersSale> list_all_child_orders = list(wrapper2);
            //需要校验下是否有重复的
            listAllOrderSales.addAll(list_all_child_orders);

            // 根据 id 去重（保留最后一个出现的对象）
            listAllOrderSales = listAllOrderSales.stream()
                    .collect(Collectors.toMap(
                            OrdersSale::getId,  // 键：id
                            order -> order,      // 值：对象本身
                            (existing, replacement) -> replacement // 如果 id 重复，保留后者
                    ))
                    .values()
                    .stream()
                    .toList();
        }
        return listAllOrderSales;
    }


}




