package com.lans.scm.controller;

import cn.hutool.core.util.StrUtil;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeliveryType;
import com.lans.scm.common.OrderState;
import com.lans.scm.common.OrderType;
import com.lans.scm.common.YsType;
import com.lans.scm.service.*;
import com.lans.scm.util.AddressUtils;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.Result;
import org.apache.ibatis.io.ResolverUtil;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/test")
public class TestController {


    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;

    @GetMapping("/test")
    @Transactional(isolation = Isolation.REPEATABLE_READ,rollbackFor = Exception.class)//可重复读
    public Result test() {

        String ysTime = DateUtils.get_hms2();
        //1.获取所有的门店采购订单--采购验收单
        //只处理三益里和坤小宴就好
        List<Order> list_orders = orderService.lambdaQuery().eq(Order::getType, OrderType.CGYS)
                .in(Order::getEnterpriseId,List.of(11,17))
                .list();


        //2.生成验收单--已经验收的进行回填,没有验收的,创建空白的就可以
        for (Order order : list_orders) {
            boolean hasYs = order.getState() == OrderState.WEIGHTBACKDJ;
            //1.生成验收单
            Order order_ys = new Order();
            //2.进行拷贝
            BeanUtils.copyProperties(order, order_ys,"id");
            order_ys.setType(OrderType.YS);
            order_ys.setRelationId(order.getId());
            List<OrderItem> list_items = orderItemService.lambdaQuery().eq(OrderItem::getOrderId, order.getId()).list();

            //3.已经验收了
            if (hasYs){
                order_ys.setYsType(YsType.DIANZICHENG);//电子秤
                order_ys.setYsTime(ysTime);

                BigDecimal bg_sum = list_items.stream()
                        .filter(item -> !StrUtil.isEmptyIfStr(item.getActualCount()) && !StrUtil.isEmptyIfStr(item.getActualPrice()))
                        .map(item -> new BigDecimal(item.getActualCount()).multiply(new BigDecimal(item.getActualPrice())))
                        .reduce(BigDecimal::add).orElse(BigDecimal.ZERO);

                order_ys.setMoney(bg_sum);
            }

            //4.进行保存--验收单
            orderService.save(order_ys);



            //5.详单进行
            if (hasYs){
                for (OrderItem item : list_items) {
                    OrderItem item_ys = new OrderItem();
                    BeanUtils.copyProperties(item, item_ys,"id");
                    item_ys.setOrderId(order_ys.getId());
                    item_ys.setRelationItemId(item.getId());
                    item_ys.setOrderType(OrderType.YS);
                    item_ys.setDeliveryType(DeliveryType.ZHISONG);
                    item_ys.setYsTime(ysTime);
                    //计算金额
                    if (!StrUtil.isEmptyIfStr(item.getActualPrice()) && !StrUtil.isEmptyIfStr(item.getActualCount())){
                        BigDecimal bg_sum = new BigDecimal(item.getActualPrice()).multiply(new BigDecimal(item.getActualCount()));
                        item_ys.setMoney(bg_sum);
                    }
                    orderItemService.save(item_ys);
                }
            }else{
                for (OrderItem item : list_items) {
                    OrderItem item_ys = new OrderItem();
                    BeanUtils.copyProperties(item, item_ys,"id");
                    item_ys.setOrderId(order_ys.getId());
                    item_ys.setRelationItemId(item.getId());
                    item_ys.setOrderType(OrderType.YS);
                    item_ys.setDeliveryType(DeliveryType.ZHISONG);

                    orderItemService.save(item_ys);
                }
            }
        }

        return Result.success();
    }


    @GetMapping("/test2")
    @Transactional(isolation = Isolation.REPEATABLE_READ,rollbackFor = Exception.class)//可重复读
    public Result test2() {
        List<Order> list_orders = orderService.lambdaQuery().eq(Order::getType, OrderType.CGYS)
                .in(Order::getEnterpriseId, List.of(11, 17))
                .list();

        List<Long> list_order_ys_ids = list_orders.stream().map(Order::getId).toList();
        boolean update = orderService.lambdaUpdate()
                .set(Order::getType, OrderType.CG)
                .in(Order::getId, list_order_ys_ids)
                .update();

        boolean update1 = orderItemService.lambdaUpdate()
                .set(OrderItem::getOrderType, OrderType.CG)
                .set(OrderItem::getDeliveryType,DeliveryType.ZHISONG)
                .in(OrderItem::getOrderId, list_order_ys_ids)
                .update();

        return  Result.success();
    }

    @GetMapping("/test3")
    @Transactional(isolation = Isolation.REPEATABLE_READ,rollbackFor = Exception.class)//可重复读
    public Result test3() {
        List<Order> list_orders = orderService.lambdaQuery().eq(Order::getType, OrderType.YS)
                .in(Order::getEnterpriseId, List.of(11, 17))
                .list();

        for (Order order : list_orders) {
            Order order_cg = orderService.getById(order.getRelationId());
            if (order_cg != null){
                order.setCreateTime(order_cg.getPlainTime());
            }
        }

        boolean b = orderService.updateBatchById(list_orders);

        return  Result.success();
    }
}































