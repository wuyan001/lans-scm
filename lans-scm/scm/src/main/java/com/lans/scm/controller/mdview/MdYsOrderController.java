package com.lans.scm.controller.mdview;

import cn.hutool.core.lang.Pair;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeliveryType;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.OrderType;
import com.lans.scm.common.YsType;
import com.lans.scm.service.*;
import com.lans.scm.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("mdview/ys")
public class MdYsOrderController {
    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    DeptService deptService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    OrderItemPurchaseDetailService orderItemPurchaseDetailService;


    //获取入库单据
    @GetMapping("/getYsOrders")
    public Result getYsOrders(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                       @RequestParam(name = "pageSize", defaultValue = "10") Long pageSize,
                       @DateTimeFormat(pattern = "yyyy-MM-dd") String startTime,
                       @DateTimeFormat(pattern = "yyyy-MM-dd") String endTime,
                        String orderCode, String supplierName) {

        //厨师长
        User user = LansTools.getUser();
        //要使用倒序
        QueryWrapper<Order> queryWrapper = new QueryWrapper<Order>()
                .eq("mdId",user.getMdId())
                .eq("type",OrderType.YS)
//                .eq("state", OrderState.WEIGHTBACKDJ)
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
                queryWrapper.like("createTime", startTime); //包含即可
            } else {
                queryWrapper.ge("createTime", startTime);
                queryWrapper.le("createTime", endTime);
            }
        }



        if (ObjectUtil.isNotEmpty(orderCode)) {
            queryWrapper.like("code", orderCode);
        }
        if (ObjUtil.isNotEmpty(supplierName)) {
            queryWrapper.like("supplierName", supplierName);
        }
        Page<Order> page = orderService.page(new Page<>(currentPage, pageSize), queryWrapper);
        page.getRecords().forEach(order -> {
            List<OrderItem> list = orderItemService.list(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()));
            Pair<BigDecimal, BigDecimal> orderPairSum = OrderUtils.getOrderPairSum(list);
            order.setSum(orderPairSum.getKey().toPlainString());
            order.setActualSum(orderPairSum.getValue().toPlainString());
            //状态---未验收---已验收/未入库,已入库
        });
        return Result.success(page);
    }


    @GetMapping("/getYsById")
    public Result getYsById(int orderId) {
        Order order = orderService.getById(orderId);
        Dept dept_md = deptService.getById(order.getMdId());
        order.setMdName(dept_md == null ? "" : dept_md.getDeptName());
        //需要收货人,联系方式,门店地址
        order.setLinkman(dept_md == null ? "" : dept_md.getManager());
        order.setLikmanmobile(dept_md == null ? "" : dept_md.getPhone());
        order.setAddress(dept_md == null ? "" : dept_md.getAddress());
        List<OrderItem> items = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", orderId));

         //如果当前没有入库---判断是否都是日配
//        if (!order.isInbound()){
//            //判断他的每个货品是否是日配
//            boolean isAllDayCare = items.stream().allMatch(OrderItem::isDaycare);
//            //如果都是日配---那么不进仓库---方便pc显示,直接默认已入库即可
//            order.setInbound(isAllDayCare);
//        }

        //计算金额
        Pair<BigDecimal, BigDecimal> orderPairSum = OrderUtils.getOrderPairSum(items);
        order.setSum(orderPairSum.getKey().toPlainString());
        order.setActualSum(orderPairSum.getValue().toPlainString());
        order.setList_items(items);

        return Result.success(order);
    }



    @PostMapping("/submitYs")
    @Transactional(rollbackFor = Exception.class)
    public Result submitYs(@RequestBody Order order) {

        String hms = DateUtils.get_hms2();

        for (OrderItem item : order.getList_items()) {
            //3.给总部采购验收单进行反写----要是代送的话
            if (item.getDeliveryType() == DeliveryType.NOSETTING) {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return Result.error(item.getGoodsName() + ":总部未确认,请联系总部!");
            } else if (item.getDeliveryType() == DeliveryType.DAISONG) {
                Result result = orderItemPurchaseDetailService.reversePurchaseItemDetail(item);
                if (result.getCode() != ResultCode.SUCCESS.getCode()) {
                    TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                    return result;
                }

            }
            item.setYsTime(hms);
        }
        order.setYsTime(hms);
        order.setYsType(YsType.SHOUDONG);

        orderService.updateById(order);
        orderItemService.updateBatchById(order.getList_items());
        return Result.success();
    }
}



















