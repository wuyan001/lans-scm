package com.lans.scm.service;

import cn.hutool.core.lang.Pair;
import com.lans.scm.bean.OrderItemPurchase;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lans.scm.json.PurchaseInTransitInfo;

import java.util.List;

/**
* @author lsg
* @description 针对表【order_item_purchase】的数据库操作Service
* @createDate 2026-01-12 18:18:04
*/
public interface OrderItemPurchaseService extends IService<OrderItemPurchase> {

    PurchaseInTransitInfo getPurchaseInTransitInfo(int goodsId);
    Pair<String,String> getPairSaleRelaitonIds(List<OrderItemPurchase> list);
    Pair<String,String> getPairPtPtmIds(List<OrderItemPurchase> list);

}
