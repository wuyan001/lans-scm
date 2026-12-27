package com.lans.scm.controller.mdview;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.InventoryFlowType;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderItemUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RequestMapping("/mdview/chuku")
@RestController
public class MdChuKuController {

    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    OrdersPickService ordersPickService;
    @Autowired
    OrderItemPickService orderItemPickService;
    @Autowired
    OrderChukuService orderChukuService;
    @Autowired
    OrderItemChukuService orderItemChukuService;
    @Autowired
    InventoryService inventoryService;

    @Autowired
    InventoryItemsService inventoryItemsService;


    /**
     * 领料单出库
     */
    @PostMapping("/saveMdPickChuKuOrder")
    @Transactional(rollbackFor = Exception.class)
    public Result saveMdPickChuKuOrder(@RequestBody OrdersPick order) throws Exception {

        //查找本地是否已经是出库了
        OrdersPick order_local = ordersPickService.getById(order.getId());
        if (order_local == null) {
            return Result.error("领料单不存在");
        }
        if (order_local.getOrderChukuId() != null) {
            return Result.error("该领料单已经出库过了");
        }

        orderChukuService.saveMdPickChuKuOrder(order);

        return Result.success();
    }

    @GetMapping("/list_md_chuku")
    public Result list_md_chuku(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                                @RequestParam(name = "pageSize", defaultValue = "10") Long pageSize,
                                @DateTimeFormat(pattern = "yyyy-MM-dd") String startTime,
                                @DateTimeFormat(pattern = "yyyy-MM-dd") String endTime,
                                String orderCode) {

        User user = LansTools.getUser();
        LambdaQueryWrapper<OrderChuku> eq = new LambdaQueryWrapper<OrderChuku>().eq(OrderChuku::getDeptId, user.getMdId())
                .orderByDesc(OrderChuku::getId);
        if (ObjectUtil.isNotEmpty(startTime) && ObjectUtil.isNotEmpty(endTime)) {
            if (startTime.equals(endTime)) {
                eq.like(OrderChuku::getPlainTime, startTime); //包含即可
            } else {
                endTime = endTime + " 23:59:59";
                eq.ge(OrderChuku::getPlainTime, startTime)
                        .le(OrderChuku::getPlainTime, endTime);
            }
        }
        if (ObjectUtil.isNotEmpty(orderCode)) {
            eq.like(OrderChuku::getCode, orderCode);
        }
        Page<OrderChuku> page = orderChukuService.page(new Page<>(currentPage, pageSize), eq);
        page.getRecords().forEach(orderChuku -> {
            if (orderChuku.getType() == InventoryFlowType.PICK) {
                orderChuku.setOrderPick(ordersPickService.getById(orderChuku.getOrderId()));
            } else {
                orderChuku.setOrderPick(null);
            }
        });
        return Result.success(page);
    }


    @GetMapping("/getById")
    public Result getById(int orderChukuId){
        OrderChuku order = orderChukuService.getById(orderChukuId);
        List<OrderItemChuku> list_items = orderItemChukuService.list(new LambdaQueryWrapper<OrderItemChuku>().eq(OrderItemChuku::getOrderId, orderChukuId));

        if (order.getType() == InventoryFlowType.PICK) {
            //领料单---不计算金额，详单取 order_item_pick
            order.setOrderPick(ordersPickService.getById(order.getOrderId()));
            for (OrderItemChuku item : list_items) {
                item.setPickItem(orderItemPickService.getById(item.getOrderItemId()));
            }
            order.setList_items(list_items);
            return Result.success(order);
        }

        order.setOrderPick(null);
        BigDecimal bg_sum = new BigDecimal("0");
        for (OrderItemChuku item : list_items) {
            OrderItem orderItem = orderItemService.getById(item.getOrderItemId());
            //计算单个的订货金额
            BigDecimal orderItemSum = OrderItemUtils.getItemOrderSumWithRatio(orderItem);
            bg_sum = bg_sum.add(orderItemSum);
            item.setOrderItem(orderItem);
        };
        order.setList_items(list_items);
        order.setSum(bg_sum.toPlainString());
        return Result.success(order);
    }
}


























