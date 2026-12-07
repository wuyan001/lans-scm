package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.*;
import com.lans.scm.common.BillType;
import com.lans.scm.service.DeptService;
import com.lans.scm.service.OrderItemReconcileService;
import com.lans.scm.service.OrderReconcileService;
import com.lans.scm.mapper.OrdersReconcileMapper;
import com.lans.scm.service.OrdersPurchaseService;
import com.lans.scm.util.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author lsg
* @description 针对表【orders_reconcile】的数据库操作Service实现
* @createDate 2026-08-01 16:04:42
*/
@Service
public class OrderReconcileServiceImpl extends ServiceImpl<OrdersReconcileMapper, OrderReconcile>
    implements OrderReconcileService {

    @Autowired
    DeptService deptService;
    @Autowired
    OrdersPurchaseService ordersPurchaseService;
    @Autowired
    OrderItemReconcileService orderItemReconcileService;


    @Override
    public OrderReconcile generateReconcileByOrderPurchaseYs(OrdersPurchase order_purchase, List<OrderItemPurchase> list_items, int billType) {
        Dept dept_pszx = deptService.getPszxDept(order_purchase.getEnterpriseId());
        OrderReconcile order_reconcile = new OrderReconcile();
        order_reconcile.setOrderPurchaseYsId(order_purchase.getId());
        order_reconcile.setYsTime(order_purchase.getYsTime());
        order_reconcile.setYsMoney(order_purchase.getYsSum());
        order_reconcile.setBillType(BillType.ZB2SUPPLIER);
        order_reconcile.setCount(order_purchase.getCount());
        order_reconcile.setPurchaseDeptId(dept_pszx.getId());
        order_reconcile.setPurchaseDeptName(dept_pszx.getDeptName());
        order_reconcile.setSupplierId(order_purchase.getSupplierId());
        order_reconcile.setEnterpriseId(order_purchase.getEnterpriseId());
        order_reconcile.setSupplierName(order_purchase.getSupplierName());
        order_reconcile.setOrderYsCode(order_purchase.getCode());
        order_reconcile.setCode("RCO-"+ DateUtils.get_hms());
        save(order_reconcile);
        //生成对账详单
        for (OrderItemPurchase item_ys_purchase : list_items) {
            OrderItemReconcile item_reconcile = new OrderItemReconcile();
            item_reconcile.setYsPurchaseItemId(item_ys_purchase.getId());
            item_reconcile.setOrderPurchaseId(order_purchase.getId());
            item_reconcile.setOrderId(order_reconcile.getId());
//                        item_reconcile.setOrderYsId(order_purchase_ys.getId());
            item_reconcile.setBillType(BillType.ZB2SUPPLIER);


            item_reconcile.setGoodsId(item_ys_purchase.getGoodsId());
            item_reconcile.setGoodsName(item_ys_purchase.getGoodsName());
            item_reconcile.setGoodsSpec(item_ys_purchase.getSpec());
            item_reconcile.setGoodsUnit(item_ys_purchase.getUnit());
            item_reconcile.setOrderCount(item_ys_purchase.getRequireCount());
            item_reconcile.setPurchaseCount(item_ys_purchase.getPurchaseCount()); //使用采购量
            item_reconcile.setYsCount(item_ys_purchase.getYsCount());
            item_reconcile.setYsPrice(item_ys_purchase.getYsPrice());
            item_reconcile.setYsMoney(item_ys_purchase.getYsSum());
            item_reconcile.setSupplierId(order_purchase.getSupplierId());
            item_reconcile.setPurchaseDeptId(dept_pszx.getId());


            orderItemReconcileService.save(item_reconcile);
        }



        return order_reconcile;
    }
}




