package com.lans.scm.controller.mdview;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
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
    OrderChukuService orderChukuService;
    @Autowired
    OrderItemChukuService orderItemChukuService;
    @Autowired
    InventoryService inventoryService;

    @Autowired
    InventoryItemsService inventoryItemsService;


    /**
     * 和电子秤验收时对应------领料单
     */
    @PostMapping("/saveMdPickChuKuOrder")
    @Transactional(rollbackFor = Exception.class)
    public Result saveMdPickChuKuOrder(@RequestBody Order order) throws Exception {
        orderChukuService.saveMdPickChuKuOrder(order);

//        User user = LansTools.getUser();
//
//        //1.先判断order验收了没有--需要吗？
//
//
//        String code = "CKMDLL" + DateUtils.get_hms() + user.getId();
//        //创建出库单
//        OrderChuku orderChuku = new OrderChuku();
//        orderChuku.setOrderId(order.getId());
//        orderChuku.setCode(code);
//        orderChuku.setUid(user.getId());
//        orderChuku.setDeptId(user.getMdId());
//        orderChuku.setUname(user.getNickname());
//        orderChuku.setCount(order.getCount());
//        orderChuku.setFlag("领料出库");
//        orderChuku.setPlainTime(order.getPlainTime());
//        orderChukuService.save(orderChuku);
//
//        //查询门店的仓库
//        //使用此时服务器上的仓库数据---门店肯定有一个仓库了
//        Inventory inventory = inventoryService.getOne(new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeptId, user.getMdId()));
//        for (OrderItem item : order.getList_items()) {
//            //创建出库详单
//            OrderItemChuku itemChuku = new OrderItemChuku();
//            itemChuku.setPid(orderChuku.getId());
//            itemChuku.setOrderItemId(item.getId());
//            //出库量
//            itemChuku.setOutCount(item.getActualCount());
//            itemChuku.setUid(user.getId());
//            itemChuku.setUname(user.getNickname());
//            itemChuku.setGoodsId(item.getGoodsId());
//
//
//            InventoryItems inventoryItems = inventoryItemsService.getById(item.getInventoryItems());
//
//            if (inventoryItems == null) {
//                inventoryItems = new InventoryItems();
//                inventoryItems.setInventoryId(inventory.getId());
//                inventoryItems.setGoodsId(Long.valueOf(item.getGoodsId()));
//                inventoryItems.setDeptId(user.getMdId());
//                inventoryItems.setCount("0");
//                inventoryItems.setUpdateUid(user.getId());
//                inventoryItems.setEnterpriseId(user.getEnterpriseId());
//                inventoryItems.setCostPrice("0");
//            }
//
//
//            itemChuku.setInventoryId(inventoryItems.getInventoryId());
//            itemChuku.setInventoryName(inventory.getInventoryName());
//            //计算剩余量
//
//            double remaion_count = new BigDecimal(inventoryItems.getCount()).subtract(new BigDecimal(item.getActualCount())).doubleValue();
//
//            //仓库数量更新
//            itemChuku.setTempStoreCount(remaion_count + "");
//            inventoryItems.setCount(remaion_count + "");
//
//            inventoryItemsService.saveOrUpdate(inventoryItems);
//            orderItemChukuService.save(itemChuku);
//
//            //状态应当改变了
//        }
//
//        //完成出库---更新旧的验收单上的状态
//        order.setShipped(true);
//        orderService.updateById(order);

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
            Order order = orderService.getById(orderChuku.getOrderId());
            orderChuku.setOrderPick(order);
        });
        return Result.success(page);
    }


    @GetMapping("/getById")
    public Result getById(int orderChukuId){
        OrderChuku order = orderChukuService.getById(orderChukuId);
        Order order_pick = orderService.getById(order.getOrderId());
        order.setOrderPick(order_pick);

        BigDecimal bg_sum = new BigDecimal("0");
        List<OrderItemChuku> list_items = orderItemChukuService.list(new LambdaQueryWrapper<OrderItemChuku>().eq(OrderItemChuku::getOrderId, orderChukuId));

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


























