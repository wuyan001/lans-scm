package com.lans.scm.controller.psview.md;


import cn.hutool.core.lang.Pair;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.Order;
import com.lans.scm.bean.OrderItem;
import com.lans.scm.bean.Supplier;
import com.lans.scm.common.OrderType;
import com.lans.scm.service.OrderItemService;
import com.lans.scm.service.OrderService;
import com.lans.scm.service.SupplierService;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RequestMapping("/psmd")
@RestController
public class PsMdOrderListController {

    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    SupplierService supplierService;

    @GetMapping("/getListByDate")
    public Result getListByDate(String date,String mdName, int currentPage, int pageSize){
        //获取配送中心
        int enterPriseId = LansTools.getEnterPriseId();

        Supplier pszx = supplierService.getPszx(enterPriseId);

        LambdaQueryWrapper<Order> queryWrapper = new LambdaQueryWrapper<Order>()
                .like(Order::getPlainTime, date)
                .eq(Order::getEnterpriseId, enterPriseId)
                .eq(Order::getSupplierId, pszx.getId())
                .eq(Order::getType, OrderType.YS);

        if (!StrUtil.isEmptyIfStr(mdName)){
            queryWrapper.like(Order::getDeptName, mdName);
        }
        Page<Order> page = orderService.page(new Page<>(currentPage, pageSize), queryWrapper);
        page.getRecords().forEach(order -> {
            List<OrderItem> list = orderItemService.list(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()));
            Pair<BigDecimal, BigDecimal> orderPairSum = OrderUtils.getOrderPairSum(list);
            order.setSum(orderPairSum.getKey().toPlainString());
        });
        return  Result.success(page);
    }




}
