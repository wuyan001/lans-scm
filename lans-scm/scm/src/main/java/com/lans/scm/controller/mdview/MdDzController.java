package com.lans.scm.controller.mdview;

import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.DzState;
import com.lans.scm.common.OrderType;
import com.lans.scm.service.DeptService;
import com.lans.scm.service.OrderItemDzsService;
import com.lans.scm.service.OrderItemService;
import com.lans.scm.service.OrderService;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderItemUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/mddz")
public class MdDzController {
    @Autowired
    OrderItemDzsService orderItemDzsService;
    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    DeptService deptService;

    @GetMapping("/list")
    public Result list(@DateTimeFormat(pattern = "yyyy-MM-dd") String startTime,
                       @DateTimeFormat(pattern = "yyyy-MM-dd") String endTime,
                       String orderCode, String supplierName, int state) {
        User user = LansTools.getUser();

        //获取门店已入库的单据
        LambdaQueryWrapper<Order> eq = new LambdaQueryWrapper<Order>()
                .eq(Order::getMdId, user.getMdId())
//                .eq(Order::isInbound, true)
                .isNotNull(Order::getOrderRukuId)
                .eq(Order::getType, OrderType.YS)
                .orderByDesc(Order::getId);
        //时间
        if (ObjectUtil.isNotEmpty(startTime) && ObjectUtil.isNotEmpty(endTime)) {
            //格式化时间
            if (startTime.equals(endTime)) {
                eq.like(Order::getPlainTime, startTime);
            } else {
                String endTime_s = endTime + " 23:59:59";
                eq.ge(Order::getPlainTime, startTime)
                        .le(Order::getPlainTime, endTime_s);
            }
        }
        if (ObjectUtil.isNotEmpty(orderCode)) {
            eq.like(Order::getCode, orderCode);
        }
        if (ObjUtil.isNotEmpty(supplierName)) {
            eq.like(Order::getSupplierName, supplierName);
        }

        List<Order> list = orderService.list(eq);

        list.forEach(order -> {
            int dzState = orderService.getDzState(order);
            order.setDzState(dzState);
        });

        if (state == 0 ){ //全部

        } else if (state == DzState.DZUN) { //未对账
             list= list.stream().filter(order -> order.getDzState() == DzState.DZUN).toList();
        } else if (state == DzState.DZING) {//对账中
            list= list.stream().filter(order -> order.getDzState() == DzState.DZUN || order.getDzState() == DzState.DZCY).toList();
        } else if (state == DzState.DZEND) {//已对账
            list= list.stream().filter(order -> order.getDzState() == DzState.DZEND).toList();

        } else if (state == DzState.DZCY) {//有差异
            list= list.stream().filter(order -> order.getDzState() == DzState.DZCY).toList();
        }
        return Result.success(list);
    }

    @GetMapping("/getById")
  public Result getById(long orderId) {
        Order order = orderService.getById(orderId);
        Dept dept_md = deptService.getById(order.getMdId());
        order.setMdName(dept_md == null ? "" : dept_md.getDeptName());
        //需要收货人,联系方式,门店地址
        order.setLinkman(dept_md == null ? "" : dept_md.getManager());
        order.setLikmanmobile(dept_md == null ? "" : dept_md.getPhone());
        order.setAddress(dept_md == null ? "" : dept_md.getAddress());
        List<OrderItem> items = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", orderId));

        //计算金额
//        Pair<BigDecimal, BigDecimal> orderPairSum = OrderUtils.getOrderPairSum(items);

        BigDecimal bg_order_sum = new BigDecimal("0");
        BigDecimal bg_order_actualsum = new BigDecimal("0");
        BigDecimal bg_order_dzsum = new BigDecimal("0");
        for (OrderItem orderItem : items) {
            bg_order_sum = bg_order_sum.add(OrderItemUtils.getItemOrderSumWithRatio(orderItem));
            bg_order_dzsum = bg_order_dzsum.add(OrderItemUtils.getItemDzSum(orderItem));
            bg_order_actualsum = bg_order_actualsum.add(OrderItemUtils.getItemActualSum(orderItem));
        }



        order.setSum(bg_order_sum.toPlainString());
        order.setActualSum(bg_order_actualsum.toPlainString());
        order.setDzSum(bg_order_dzsum.toPlainString());
        order.setList_items(items);

        return Result.success(order);
  }

  @GetMapping("/getDzDetail")
  public Result getDzDetail(int orderItemId){
      List<OrderItemDzs> list = orderItemDzsService.list(new LambdaQueryWrapper<OrderItemDzs>()
              .eq(OrderItemDzs::getYsItemId, orderItemId)
              .orderByDesc(OrderItemDzs::getDzTime));
      return  Result.success(list);
  }
}






















