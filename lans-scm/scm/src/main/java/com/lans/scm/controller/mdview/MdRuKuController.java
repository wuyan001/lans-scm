package com.lans.scm.controller.mdview;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.OrderItemState;
import com.lans.scm.common.OrderState;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderItemUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RequestMapping("/mdview/ruku")
@RestController
public class MdRuKuController {
    @Autowired
    OrderRukuService orderRukuService;
    @Autowired
    OrderItemRukuService orderItemRukuService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    SupplierService supplierService;

    /**
     * pc上手动入库---点击按钮进行入库
     * 1.还没验收--电子秤没称---直接以订货量进行验收
     * 2.电子秤成完了--但是入库发生问题了---在这里需要重新进行入库操作一下
     */
    @PostMapping("/saveMdYsRukuOrder")
    @Transactional
    public Result saveMdYsRukuOrder(@RequestBody Order order) {
        //1.先判断是否验收了--如果没有验收,那么手动进行验收
        Order order_local = orderService.getById(order.getId());
        if (StrUtil.isEmptyIfStr(order.getYsTime())) {
            //1.更新详单
            order.getList_items().forEach(item -> {
                //1.验收单进行更新
                orderItemService.update(new UpdateWrapper<OrderItem>()
                        .eq("id", item.getId())
                        .set("updateTime", item.getUpdateTime())
                        .set("image64", item.getImage64())
//                        .set("state", OrderItemState.WEIGHTBACKDJ)
                        .set("ysTime", item.getYsTime())
                        .set("actualCount", item.getActualCount())
                        .set("weightCount", item.getWeightCount())
                        .set("actualPrice", item.getActualPrice())
                );
                //2. 原始单据中详单，订单进行更新
                if (StrUtil.isNotEmpty(item.getSubids())) {
                    String[] list_oi_ids = item.getSubids().split(",");
                    for (String oi_id : list_oi_ids) {
                        OrderItem item_orign = orderItemService.getById(oi_id);
                        orderItemService.update(new UpdateWrapper<OrderItem>()
                                .eq("id", item_orign.getId())
//                                .set("state", OrderItemState.WEIGHTBACKDJ)
                        );
                        //3.校验他所在的单据是否可以整单关闭了
                        List<OrderItem> list_items_origin = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", item_orign.getOrderId()));
//                        if (list_items_origin.stream().allMatch(item_origin -> item_origin.getState() == OrderItemState.WEIGHTBACKDJ)) {
//                            orderService.update(new UpdateWrapper<Order>().eq("id", item_orign.getOrderId()).set("state", OrderState.WEIGHTBACKDJ));
//                        }

                    }
                }
            });
            //2.更新订单
            order_local.setYsTime(DateUtils.get_hms2());
//            order_local.setState(OrderState.WEIGHTBACKDJ);
            orderService.updateById(order_local);
        }

        //2.生成入库单及流水那些
        List<OrderItem> list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order_local.getId()));
        order_local.setList_items(list_items);
        orderRukuService.saveMdYsRukuOrder(order_local);
        return Result.success();
    }

    @GetMapping("/saveMdYsRukuOrder2")
    @Transactional
    public Result saveMdYsRukuOrder2(String orderIds) {
        //1.生成验收入库单---门店的验收入库单---入谁的仓库呢?????
        List<Order> list_orders_ys = orderService.lambdaQuery().inSql(Order::getId, orderIds).list();

        for (Order order_ys : list_orders_ys) {
            //没有结算关系--直接跳过即可
            if (!order_ys.isMd2ZbSettleFlag()){
                continue;
            }
            List<OrderItem> list_items = orderItemService.lambdaQuery()
                    .eq(OrderItem::getOrderId, order_ys.getId())
                    .list();
            order_ys.setList_items(list_items);
            OrderRuku orderRuku = orderRukuService.saveMdYsRukuOrder(order_ys);
            //更新原始订单
            orderService.lambdaUpdate()
                    .eq(Order::getId,order_ys.getId())
                    .set(Order::getOrderRukuId,orderRuku.getId())
                    .update();
        }
        return Result.success();
    }







    @GetMapping("/list_md_ruku")
    public Result list_md_ruku(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                               @RequestParam(name = "pageSize", defaultValue = "10") Long pageSize,
                               @DateTimeFormat(pattern = "yyyy-MM-dd") String startTime,
                               @DateTimeFormat(pattern = "yyyy-MM-dd") String endTime,
                               String orderCode) {

        User user = LansTools.getUser();
        LambdaQueryWrapper<OrderRuku> eq = new LambdaQueryWrapper<OrderRuku>().eq(OrderRuku::getDeptId, user.getMdId())
                .orderByDesc(OrderRuku::getId);
        if (ObjectUtil.isNotEmpty(startTime) && ObjectUtil.isNotEmpty(endTime)) {
            if (startTime.equals(endTime)) {
                eq.like(OrderRuku::getPlainTime, startTime); //包含即可
            } else {
                endTime = endTime + " 23:59:59";
                eq.ge(OrderRuku::getPlainTime, startTime)
                        .le(OrderRuku::getPlainTime, endTime);
            }
        }
        if (ObjectUtil.isNotEmpty(orderCode)) {
            eq.like(OrderRuku::getCode, orderCode);
        }
        Page<OrderRuku> page = orderRukuService.page(new Page<>(currentPage, pageSize), eq);
        page.getRecords().forEach(orderRuku -> {
            Order order = orderService.getById(orderRuku.getOrderId());
            orderRuku.setOrderYs(order);
        });
        return Result.success(page);
    }

    @GetMapping("/getById")
    public Result getById(int orderRuKuId) {
        OrderRuku order = orderRukuService.getById(orderRuKuId);
        Order order_ys = orderService.getById(order.getOrderId());
        order.setOrderYs(order_ys);

        BigDecimal bg_sum = new BigDecimal("0");
        List<OrderItemRuku> list_items = orderItemRukuService.list(new LambdaQueryWrapper<OrderItemRuku>().eq(OrderItemRuku::getOrderId, orderRuKuId));

        for (OrderItemRuku item : list_items) {
            OrderItem orderItem = orderItemService.getById(item.getOrderItemId());
            //计算单个的订货金额
            BigDecimal orderItemSum = OrderItemUtils.getItemOrderSumWithRatio(orderItem);
            bg_sum = bg_sum.add(orderItemSum);
            item.setOrderItem(orderItem);
        }
        ;
        order.setList_items(list_items);
        order.setSum(bg_sum.toPlainString());
        return Result.success(order);
    }
}














































