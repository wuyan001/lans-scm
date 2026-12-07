package com.lans.scm.controller.pszx;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.OrderType;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequestMapping("/pszx/chuku")
@RestController
public class PszxChuKuController {
    @Autowired
    OrderChukuService orderChukuService;
    @Autowired
    OrderItemChukuService orderItemChukuService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    OrderService orderService;
    @Autowired
    DeptService deptService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    private SupplierService supplierService;

    @GetMapping("/list_pszx_chuku")
    public Result list_pszx_chuku(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                                  @RequestParam(name = "pageSize", defaultValue = "10") Long pageSize,
                                  @DateTimeFormat(pattern = "yyyy-MM-dd") String startTime,
                                  @DateTimeFormat(pattern = "yyyy-MM-dd") String endTime,
                                  Integer deptId) {
//                                 String deptName) {

        User user = LansTools.getUser();
        Dept dept_pszx = deptService.getPszxDept(user.getEnterpriseId());
        LambdaQueryWrapper<OrderChuku> eq = new LambdaQueryWrapper<OrderChuku>()
                .eq(OrderChuku::getDeptId, dept_pszx.getId())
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
        if (deptId != null) {
            eq.exists("select 1 from orders where orders.id = orderschuku.orderId and orders.deptId =" + deptId);
        }
        Page<OrderChuku> page = orderChukuService.page(new Page<>(currentPage, pageSize), eq);
        page.getRecords().forEach(orderChuku -> {
            Order order = orderService.getById(orderChuku.getOrderId());
            orderChuku.setOrderYs(order);
        });
        return Result.success(page);
    }


    @GetMapping("/list_pszx_chuku2")
    public Result list_pszx_chuku2(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                                   @RequestParam(name = "pageSize", defaultValue = "10") Long pageSize,
                                   @DateTimeFormat(pattern = "yyyy-MM-dd") String startTime,
                                   @DateTimeFormat(pattern = "yyyy-MM-dd") String endTime,
                                   Integer deptId) {
//                                 String deptName) {

        User user = LansTools.getUser();


        Supplier supplier_pszx = supplierService.getPszx(user.getEnterpriseId());
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .eq(Order::getSupplierId, supplier_pszx.getId())
                .eq(Order::getType, OrderType.CG);
        if (ObjectUtil.isNotEmpty(startTime) && ObjectUtil.isNotEmpty(endTime)) {
            if (startTime.equals(endTime)) {
                wrapper.like(Order::getPlainTime, startTime); //包含即可
            } else {
                endTime = endTime + " 23:59:59";
                wrapper.ge(Order::getPlainTime, startTime)
                        .le(Order::getPlainTime, endTime);
            }
        }
        if (deptId != null) {
            wrapper.eq(Order::getMdId,deptId);
        }

        Page<Order> page = orderService.page(new Page<>(currentPage, pageSize), wrapper);
        return Result.success(page);
    }


    @GetMapping("/getById")
    public Result getById(long orderId) {
        OrderChuku order = orderChukuService.getById(orderId);

        List<OrderItemChuku> list = orderItemChukuService.list(new LambdaQueryWrapper<OrderItemChuku>().eq(OrderItemChuku::getOrderId, order.getId()));
        if (StrUtil.isEmptyIfStr(order.getOutboundTime())) {
            //如果没有完成出库--那么每个货品需要进行推荐仓库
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

    @GetMapping("/getById2")
    public Result getById2(long orderId) {
        Order order = orderService.getById(orderId);
        List<OrderItem> list = orderItemService.lambdaQuery().eq(OrderItem::getOrderId, orderId).list();
        order.setList_items(list);
        return Result.success(order);
    }

    @PostMapping("/outboundOrder")
    @Transactional
    public Result outboundOrder(@RequestBody OrderChuku order) {
        //1.将原始订单的状态进行修改
//        boolean update = orderService.update(new LambdaUpdateWrapper<Order>()
//                .eq(Order::getId, order.getOrderId())
//                .set(Order::isShipped, true));
        //2.出库单时间设置
        boolean update1 = orderChukuService.update(new LambdaUpdateWrapper<OrderChuku>()
                .set(OrderChuku::getOutboundTime, DateUtils.get_hms2())
                .eq(OrderChuku::getId, order.getId()));
        //3.批量更新入库详单---详单上的inventoryId与inventoryName
        boolean update2 = orderItemChukuService.updateBatchById(order.getList_items());
        //4.库存变动与流水
        order.getList_items().forEach(item -> {
            //入库单需要更新inventoryId与inventoryName
            inventoryItemsService.updateCountByPszxYsChuKu(order.getDeptId(), item);
        });
        return Result.success();
    }

}














































