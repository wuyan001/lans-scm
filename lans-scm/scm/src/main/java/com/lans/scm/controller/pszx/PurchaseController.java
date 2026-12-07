package com.lans.scm.controller.pszx;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.OrderType;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderItemUtils;
import com.lans.scm.util.OrderUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/pszx/purchase")
public class PurchaseController {

    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    private DeptService deptService;
    @Autowired
    private OrdersPurchaseService ordersPurchaseService;
    @Autowired
    private OrderItemPurchaseService orderItemPurchaseService;

    @GetMapping("/list")
    public Result list(String plainTime) {
        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());
        Dept dept_pszx = deptService.getPszxDept(LansTools.getEnterPriseId());
        //日配---仓配补充的-----自建的
        List<Order> list = orderService.list(new LambdaQueryWrapper<Order>()
                .like(Order::getPlainTime, plainTime)
                //仓配补货的和配送中心自建的
                .and(wrapper -> wrapper.eq(Order::getType, OrderType.CGYS).eq(Order::getDeptId, dept_pszx.getId())
                        .or()
                        .nested(w -> {
                            //外采的
                            w.eq(Order::getType, OrderType.CGYS)
                                    .eq(Order::getSupplierId, supplier_pszx.getId())
                                    //需要不等于id
                                    .ne(Order::getSupplierId2, supplier_pszx.getId());
                        })

                ));

        list.forEach(order -> {
            //货品数量
            List<OrderItem> list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()));
            order.setCount(list_items.size() + "");
            //订货金额
            BigDecimal orderSum = OrderUtils.getOrderSum(list_items);
            order.setSum(orderSum.toPlainString());
        });

        return Result.success(list);
    }

    @GetMapping("/getByOrderId")
    public Result getByOrderId(long orderId) {
//        Order order = orderService.getById(orderId);

        OrdersPurchase order = ordersPurchaseService.getById(orderId);
        List<OrderItemPurchase> list_items = orderItemPurchaseService.list(new LambdaQueryWrapper<OrderItemPurchase>().eq(OrderItemPurchase::getOrderId, orderId));
        BigDecimal sum = list_items.stream().map(OrderItemPurchase::getSum).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
        order.setSum(sum);
        order.setList_items(list_items);
        return Result.success(order);
    }
}





























