package com.lans.scm.service;

import com.lans.scm.bean.InventoryZy;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lans.scm.bean.OrderItemSale;
import com.lans.scm.bean.TaskLlItem;

import java.math.BigDecimal;
import java.util.List;

/**
* @author lsg
* @description 针对表【inventory_zy】的数据库操作Service
* @createDate 2026-04-07 15:32:18
*/
public interface InventoryZyService extends IService<InventoryZy> {

    BigDecimal  getZyCount(Integer goodsId);

    BigDecimal getZyCountSubSelfBySaleItems(Integer goodsId,List<OrderItemSale> list_goodsId_items);
    BigDecimal getZyCountSelfBySaleItems(Integer goodsId,List<OrderItemSale> list_goodsId_items);
    BigDecimal getZyCountSubSelfByTaskLlItem( TaskLlItem taskLlItem);

    void  subZyCountBySaleOutInv(OrderItemSale orderItemSale);
    void  subZyCountByTaskLlOutInv(TaskLlItem taskLlItem);



}
