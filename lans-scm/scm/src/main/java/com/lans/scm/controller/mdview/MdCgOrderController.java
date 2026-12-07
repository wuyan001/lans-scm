package com.lans.scm.controller.mdview;

import cn.hutool.core.lang.Pair;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.Dept;
import com.lans.scm.bean.Order;
import com.lans.scm.bean.OrderItem;
import com.lans.scm.bean.User;
import com.lans.scm.common.OrderType;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("mdview/cg")
public class MdCgOrderController {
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


    //获取入库单据
    @GetMapping("/getCgOrders")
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
                .eq("type",OrderType.CG)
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
        });
        return Result.success(page);
    }


    @GetMapping("/getCgById")
    public Result getCgById(int orderId) {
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

}



















