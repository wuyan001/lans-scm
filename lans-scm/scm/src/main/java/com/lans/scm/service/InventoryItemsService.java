package com.lans.scm.service;

import cn.hutool.core.lang.Pair;
import com.lans.scm.bean.*;
import com.baomidou.mybatisplus.extension.service.IService;

import java.math.BigDecimal;
import java.util.List;

/**
* @author HP
* @description 针对表【inventory_goods】的数据库操作Service
* @createDate 2024-06-19 18:04:52
*/
public interface InventoryItemsService extends IService<InventoryItems> {
    List<InventoryItems> getByGoodsId(Integer goodsId, Integer deptId);
    List<InventoryItems> getByGoodsAndDeptIds(Integer goodsId, List<Integer> deptIds);
    List<InventoryItems> getByGoodsIdDepts2(Integer enterPriseId,Integer goodsId, int ... deptTypes);
    InventoryItems getByGoodsId2(Integer goodsId, Integer deptId);
    InventoryItems getByInventoryIdAndGoodsId( Integer inventoryId,Long goodsId);
//    InventoryItems getByGoodsId3(Integer inventoryId, Integer goodsId);

    //加权平均计算成本价
    Pair<BigDecimal,BigDecimal> updateAddCostPrice(InventoryItems inventoryItems, String newCount, String newPrice);
    Pair<BigDecimal,BigDecimal> updateSubtractCostPrice(InventoryItems inventoryItems, String newCount, String newPrice) throws RuntimeException;
    void updateCountByMdTuiHuo(long mdId, OrderItemReturn orderItemReturn);
    void updateCountByMdPd(long inventoryItemId, PdItem pdItem);
    void updateCountByMdYsRuKu(long mdId, OrderItemRuku rukuItem);
    void updateCountByPszxYsRuKu(long deptId, OrderItemRuku rukuItem);
    void updateCountByMdYsAutoChuKu(long mdId, OrderItemChuku chukuItem);
    void updateCountByMdPick(long mdId, OrderItemChuku chukuItem, Long pickItemId);
    void updateCountByMdPickReturn(OrderItemPickReturn itemReturn, OrdersPick pickOrder);


    BigDecimal getInventoryCount(int goodsId,int deptId);
    BigDecimal getInventoryCountByDeptIds(int goodsId,List<Integer> list_deptIds);
    BigDecimal getInventoryCount(int goodsId);
}
