package com.lans.scm.controller.pszx;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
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

@RequestMapping("/pszx/ruku")
@RestController
public class PszxRuKuController {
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
    DeptService deptService;

    @GetMapping("/list_pszx_ruku")
    public Result list_pszx_ruku(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                                 @RequestParam(name = "pageSize", defaultValue = "10") Long pageSize,
                                 @DateTimeFormat(pattern = "yyyy-MM-dd") String startTime,
                                 @DateTimeFormat(pattern = "yyyy-MM-dd") String endTime,
                                 String supplierName) {

        User user = LansTools.getUser();
        Dept dept_pszx = deptService.getPszxDept(user.getEnterpriseId());
        LambdaQueryWrapper<OrderRuku> eq = new LambdaQueryWrapper<OrderRuku>()
                .eq(OrderRuku::getDeptId, dept_pszx.getId())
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
        if (StrUtil.isNotEmpty(supplierName)){
            eq.exists("select 1 from orders where orders.id = ordersruku.orderId and orders.supplierName like '%"+supplierName+"%'");
        }


        Page<OrderRuku> page = orderRukuService.page(new Page<>(currentPage, pageSize), eq);
        page.getRecords().forEach(orderRuku -> {
            Order order = orderService.getById(orderRuku.getOrderId());
            orderRuku.setOrderYs(order);
        });
        return Result.success(page);
    }

    @GetMapping("/getById")
    public Result getById(long orderId) {
        OrderRuku order = orderRukuService.getById(orderId);

        List<OrderItemRuku> list = orderItemRukuService.list(new LambdaQueryWrapper<OrderItemRuku>().eq(OrderItemRuku::getOrderId, order.getId()));
        if (StrUtil.isEmptyIfStr(order.getInboundTime())) {
            //如果没有完成入库--那么每个货品需要进行推荐仓库
            Dept dept_pszx = deptService.getPszxDept(LansTools.getEnterPriseId());
            //1.获取一下配送中心的仓库
            List<Inventory> list_dept_inventorys = inventoryService.list(new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeptId, dept_pszx.getId()));
            list.forEach(item -> {
                //1.查询那个仓库中有这个货品
                List<Inventory> list_goods_inventorys = inventoryService.listByDeptIdAndGoodsId(dept_pszx.getId(), item.getGoodsId());
                Inventory inventory = null;
                if (list_goods_inventorys.isEmpty()) {
                    inventory = list_dept_inventorys.get(0);
                } else {
                    inventory = list_goods_inventorys.get(0);
                }
                item.setInventoryId(inventory.getId());
                item.setInventoryName(inventory.getInventoryName());
            });

        }
        order.setList_items(list);
        return Result.success(order);
    }

    @PostMapping("/inboundOrder")
    @Transactional
    public Result inboundOrder(@RequestBody OrderRuku order) {
        //1.将原始订单的状态进行修改
        boolean update = orderService.update(new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, order.getOrderId())
                .set(Order::getOrderRukuId, order.getOrderId()));
//                .set(Order::isInbound, true));
        //2.入库单时间设置
        boolean update1 = orderRukuService.update(new LambdaUpdateWrapper<OrderRuku>()
                .set(OrderRuku::getInboundTime, DateUtils.get_hms2())
                .eq(OrderRuku::getId, order.getId()));
        //3.批量更新入库详单---详单上的inventoryId与inventoryName
        boolean update2 = orderItemRukuService.updateBatchById(order.getList_items());
        //4.库存变动与流水
        order.getList_items().forEach(item -> {
            //入库单需要更新inventoryId与inventoryName
            inventoryItemsService.updateCountByPszxYsRuKu(order.getDeptId(), item);
        });
        return Result.success();
    }

}














































