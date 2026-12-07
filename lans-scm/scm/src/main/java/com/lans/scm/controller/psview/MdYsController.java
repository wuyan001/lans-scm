package com.lans.scm.controller.psview;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.Dept;
import com.lans.scm.bean.Order;
import com.lans.scm.bean.OrderItem;
import com.lans.scm.bean.Supplier;
import com.lans.scm.common.OrderType;
import com.lans.scm.service.DeptService;
import com.lans.scm.service.OrderItemService;
import com.lans.scm.service.OrderService;
import com.lans.scm.service.SupplierService;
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

@RequestMapping("/psmd/ys")
@RestController
public class MdYsController {
    @Autowired
    OrderService orderService;
    @Autowired
    DeptService deptService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    OrderItemService orderItemService;

    @GetMapping("/page")
    public Result page(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                       @RequestParam(name = "pageSize", defaultValue = "10") Long pageSize,
                       @DateTimeFormat(pattern = "yyyy-MM-dd") String startTime,
                       @RequestParam(name = "mdId") int mdId,
                       @RequestParam(name = "supplierId2") int supplierId2,
                       @DateTimeFormat(pattern = "yyyy-MM-dd") String endTime) {

        //1.获取配送中心
        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());


        //要使用倒序
        LambdaQueryWrapper<Order> eq = new LambdaQueryWrapper<Order>()
                .eq(Order::getSupplierId, supplier_pszx.getId())
                .eq(Order::getType, OrderType.CGYS)
                .orderByDesc(Order::getId);


        if (ObjectUtil.isNotEmpty(startTime) && ObjectUtil.isNotEmpty(endTime)) {
            if (startTime.equals(endTime)) {
                eq.like(Order::getPlainTime, startTime); //包含即可
            } else {
                String endTime2 = endTime + " 23:59:59";
                eq.ge(Order::getPlainTime, startTime);
                eq.le(Order::getPlainTime, endTime2);
            }
        }

        if (mdId > 0) {
            eq.eq(Order::getMdId, mdId);
        }
        if (supplierId2 > 0) {
            eq.eq(Order::getSupplierId2, supplierId2);
//            if (supplierId2 == supplier_pszx.getId()) { //获取配送中心的单据
//                eq.eq(Order::getSupplierId, supplier_pszx.getId())
//                        .and(ew -> ew.eq(Order::getSupplierId2, 0).or().isNull(Order::getSupplierId2));
//            } else {//获取总部供应商的单据
//                eq.eq(Order::getSupplierId2, supplierId2);
//            }
        }


        Page<Order> page = orderService.page(new Page<>(currentPage, pageSize), eq);
        page.getRecords().forEach(order -> {
            //获取门店名称
            Dept dept_md = deptService.getById(order.getMdId());
            order.setMdName(dept_md == null ? "" : dept_md.getDeptName());
            order.setLinkman(dept_md.getManager());
            order.setLikmanmobile(dept_md.getPhone());
            //获取供应商名称---总部供应商的
            if (order.getSupplierId2() > 0) {
                order.setSupplierName(order.getSupplierName2()); //简易替换
            }
            //金额计算----这里的金额是采购金额
            List<OrderItem> list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()));
            BigDecimal orderPsSum = OrderUtils.getOrderYsSum(list_items);
            order.setSum(orderPsSum.toPlainString());
        });
        //依照门店的id进行排序
//        page.getRecords().sort(Comparator.comparing(Order::getMdId));
        return Result.success(page);
    }
}
