package com.lans.scm.service;

import com.lans.scm.bean.OrderItemPurchase;
import com.lans.scm.bean.OrderReconcile;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lans.scm.bean.OrdersPurchase;

import java.util.List;

/**
* @author lsg
* @description 针对表【orders_reconcile】的数据库操作Service
* @createDate 2026-08-01 16:04:42
*/
public interface OrderReconcileService extends IService<OrderReconcile> {


    OrderReconcile generateReconcileByOrderPurchaseYs(OrdersPurchase order, List<OrderItemPurchase> list_items, int billType);
}
