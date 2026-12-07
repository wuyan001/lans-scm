package com.lans.scm.service;

import com.lans.scm.bean.OrderItem;
import com.lans.scm.bean.OrdersPurchase;
import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author lsg
* @description 针对表【orders_purchase】的数据库操作Service
* @createDate 2026-01-12 18:16:46
*/
public interface OrdersPurchaseService extends IService<OrdersPurchase> {

    public String getFromOrderCodes(OrdersPurchase order);

}
