package com.lans.scm.controller.mdview;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.OrderType;
import com.lans.scm.service.DeptService;
import com.lans.scm.service.InventoryItemsService;
import com.lans.scm.service.OrderItemService;
import com.lans.scm.service.OrderService;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("mdview/pick")
public class MdPickController {
    @Autowired
    OrderService orderService;
    @Autowired
    DeptService deptService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    InventoryItemsService inventoryItemsService;


    //获取出库单据
    @GetMapping("/getPickOrders")
    public Result getPickOrders(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                                 @RequestParam(name = "pageSize", defaultValue = "10") Long pageSize,
                                 @DateTimeFormat(pattern = "yyyy-MM-dd") String startTime,
                                 @DateTimeFormat(pattern = "yyyy-MM-dd") String endTime,
                                 String orderCode) {

        //厨师长
        User user = LansTools.getUser();
        //要使用倒序
        QueryWrapper<Order> queryWrapper = new QueryWrapper<Order>()
                .eq("mdId",user.getMdId())
                .eq("type", OrderType.PICK)
                .orderByDesc("id");

        if (ObjectUtil.isNotEmpty(startTime) && ObjectUtil.isNotEmpty(endTime)) {
            //格式化时间
            if (!startTime.contains(" ")) {
                startTime = startTime + " 00:00:00";
            }
            if (!endTime.contains(" ")) {
                endTime = endTime + " 23:59:59";
            }

            if (startTime.equals(endTime)) {
                queryWrapper.like("plainTime", startTime); //包含即可
            } else {
                queryWrapper.ge("plainTime", startTime);
                queryWrapper.le("plainTime", endTime);
            }
        }


        if (ObjectUtil.isNotEmpty(orderCode)) {
            queryWrapper.like("code", orderCode);
        }
        Page<Order> page = orderService.page(new Page<>(currentPage, pageSize), queryWrapper);
//        page.getRecords().forEach(order ->{
//            //增加订货金额
//            List<OrderItem> list = orderItemService.list(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()));
//            BigDecimal orderSum = OrderUtils.getOrderSum(list);
//            order.setSum(orderSum.toPlainString());
//        });
        return Result.success(page);
    }

    @GetMapping("/getOrderByIdWithStoreCount")
    public Result getOrderByIdWithStoreCount(int orderId) {
        Order order = orderService.getById(orderId);
        Dept dept_md = deptService.getById(order.getMdId());
        order.setMdName(dept_md == null ? "" : dept_md.getDeptName());
        //需要收货人,联系方式,门店地址
        order.setLinkman(dept_md == null ? "" : dept_md.getManager());
        order.setLikmanmobile(dept_md == null ? "" : dept_md.getPhone());
        order.setAddress(dept_md == null ? "" : dept_md.getAddress());
        List<OrderItem> items = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", orderId));
        order.setList_items(items);

        //如果没有完成出库,并且这个单子的供应商是配送中心--那么就获取配送中心的库存量
//        if (!order.isShipped()) {
        if (order.getOrderChukuId() == null) {
            for (OrderItem item : items) {
                InventoryItems inventoryItems = inventoryItemsService.getByGoodsId2(item.getGoodsId(), (int) order.getMdId());
                item.setInventoryItems(inventoryItems);
                item.setStoreCount(inventoryItems == null ? "0" : inventoryItems.getCount());
//                item.setTempStoreCount(inventoryItems == null ? "0" : inventoryItems.getCount());
            }

        }
        return Result.success(order);
    }


}
