package com.lans.scm.controller.mobile.xcx;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.lans.scm.bean.Order;
import com.lans.scm.bean.OrderItem;
import com.lans.scm.common.OrderItemState;
import com.lans.scm.service.OrderItemService;
import com.lans.scm.service.OrderService;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("xcx/orderitem")
public class OrderItemXcxController {
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    OrderService orderService;

    @PostMapping("/updateOrderItem")
    public Result updateOrderItem(@RequestBody OrderItem orderItem){
        //1.状态已经下发给电子秤，那么就不允许修改
//        if (orderItem.getState() == OrderItemState.WEIGHTDJ || orderItem.getState() == OrderItemState.WEIGHTBACKDJ){
        if (!StrUtil.isEmptyIfStr(orderItem.getSubids())){
            return Result.error("订单已经下发，不允许修改");
        }else{
            //1.订单量是0的话，就删除
            float orderCount = Float.parseFloat(orderItem.getOrderCount());
            if (orderCount  == 0 ){
                orderItemService.removeById(orderItem.getId());
                //更新订单单据中的详单数量
                Order order = orderService.getById(orderItem.getOrderId());
                long orderitem_count = orderItemService.count(new QueryWrapper<OrderItem>().eq("orderId", orderItem.getOrderId()));
                order.setCount(orderitem_count+"" );
                orderService.updateById(order);
            }else{
                orderItemService.updateById(orderItem);
            }
        }

        return Result.success();
    }

    @RequestMapping("/updatePlainTime")
    @Transactional
    public Result updatePlainTime(String plainTime,long orderId){
        List<OrderItem> list_items = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", orderId));
//        boolean b = list_items.stream().anyMatch(item -> item.getState() == OrderItemState.WEIGHTDJ || item.getState() == OrderItemState.WEIGHTBACKDJ);
        boolean b = list_items.stream().anyMatch(item -> !StrUtil.isEmptyIfStr(item.getSubids()));
        if (b){
            return  Result.error("有详单已下发,不允许修改到货日期");
        }else{
            boolean plainTime1 = orderService.update(new UpdateWrapper<Order>().set("plainTime", plainTime).eq("id", orderId));
            boolean update = orderItemService.update(new UpdateWrapper<OrderItem>().set("plainTime", plainTime).eq("orderId", orderId));
            return Result.success();
        }
    }
}
