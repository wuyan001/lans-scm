package com.lans.scm.service;

import com.lans.scm.bean.OrderItem;
import com.lans.scm.bean.OrderItemPurchaseDetail;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lans.scm.util.Result;

/**
* @author lsg
* @description 针对表【order_item_purchase_detail】的数据库操作Service
* @createDate 2026-07-29 10:57:17
*/
public interface OrderItemPurchaseDetailService extends IService<OrderItemPurchaseDetail> {

    public Result reversePurchaseItemDetail(OrderItem item);

}
