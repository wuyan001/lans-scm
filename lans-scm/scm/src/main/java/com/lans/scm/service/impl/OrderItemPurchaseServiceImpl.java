package com.lans.scm.service.impl;

import cn.hutool.core.lang.Pair;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Goods;
import com.lans.scm.bean.OrderItemPurchase;
import com.lans.scm.common.MaterialTypes;
import com.lans.scm.common.PurchaseType;
import com.lans.scm.json.PurchaseInTransitInfo;
import com.lans.scm.mapper.GoodsMapper;
import com.lans.scm.service.OrderItemPurchaseService;
import com.lans.scm.mapper.OrderItemPurchaseMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
* @author lsg
* @description 针对表【order_item_purchase】的数据库操作Service实现
* @createDate 2026-01-12 18:18:04
*/
@Service
public class OrderItemPurchaseServiceImpl extends ServiceImpl<OrderItemPurchaseMapper, OrderItemPurchase>
    implements OrderItemPurchaseService{
    @Autowired
    GoodsMapper goodsMapper;


    @Override
    public PurchaseInTransitInfo getPurchaseInTransitInfo(int goodsId) {


        List<OrderItemPurchase> list_purchase_items = lambdaQuery().eq(OrderItemPurchase::getGoodsId, goodsId)
                .eq(OrderItemPurchase::getType, PurchaseType.request) //申购单---没有完成入库的申购单---只能用申购单---是否完成了入库
                .list();

        //list_purchase_items这个是所有的--还需要扣减呢
//        for (OrderItemPurchase item : list_purchase_items) {
//            if (!StrUtil.isEmptyIfStr(item.getChildrenPurchaseItemId())){//下发采购了
//                //需要判断采购是否入库了----如果入库了---那么就不能计算这条申请详单了
//                OrderItemPurchase item_purchase = getById(item.getChildrenPurchaseItemId());
//                if (!StrUtil.isEmptyIfStr(item_purchase.getChildrenRukuItemId())){
//                    //移除掉这个item
//                    list_purchase_items.remove(item);
//                }
//            }
//        }
        //进行校验--如果这个详单已经完成了入库---那么就不要计算这个了
        list_purchase_items.removeIf(item ->
                !StrUtil.isEmptyIfStr(item.getChildrenPurchaseItemId()) &&
                        //获取他的采购单--如果采购单上发现入库了---那么就移除这个详单---不纳入采购在途等计算
                        !StrUtil.isEmptyIfStr(getById(item.getChildrenPurchaseItemId()).getChildrenRukuItemId())
        ); //入库就----不算占用了---这个有问题


        //在查询---直接构建的采购单---不是由申请单转入的
        List<OrderItemPurchase> list_items_caigou = lambdaQuery().eq(OrderItemPurchase::getType, PurchaseType.order)
                .isNull(OrderItemPurchase::getPids)
                .isNull(OrderItemPurchase::getChildrenRukuItemId)
                .eq(OrderItemPurchase::getGoodsId, goodsId)
                .list();
        list_purchase_items.addAll(list_items_caigou);



        PurchaseInTransitInfo purchaseInTransitInfo = new PurchaseInTransitInfo();


        BigDecimal count_purchase_in_transit = new BigDecimal("0.0");//采购在途量
        BigDecimal count_purchase_in_transit_zy = new BigDecimal("0.0");//采购在途占用量
        BigDecimal count_purchase_in_transit_available = new BigDecimal("0.0");//采购在途可用量

        Goods goods = goodsMapper.getById((long) goodsId);
        if (goods != null && goods.getMaterialTypes() !=null){
           if (goods.getMaterialTypes().contains(""+MaterialTypes.PURCHASE)){ //有采购属性才可以叠加
               for (OrderItemPurchase purchaseItem : list_purchase_items) {
                   count_purchase_in_transit = count_purchase_in_transit.add(purchaseItem.getPurchaseCount());
                   count_purchase_in_transit_zy = count_purchase_in_transit_zy.add(purchaseItem.getRequireCount());
//                   count_purchase_in_transit_available = count_purchase_in_transit_available.add(purchaseItem.getRemainCount());
               }
           }
        }
        count_purchase_in_transit_available = count_purchase_in_transit.subtract(count_purchase_in_transit_zy);
        purchaseInTransitInfo.setPurchaseInTransitCount(count_purchase_in_transit);
        purchaseInTransitInfo.setPurchaseInTransitZyCount(count_purchase_in_transit_zy);
        purchaseInTransitInfo.setCount_purchase_in_transit_available(count_purchase_in_transit_available);
        return purchaseInTransitInfo;
    }

    @Override
    public Pair<String, String> getPairSaleRelaitonIds(List<OrderItemPurchase> list_items) {
        String orderSaleIds2 = list_items.stream()
                .filter(item -> !StrUtil.isEmptyIfStr(item.getOrderSaleIds()))
                .flatMap(item -> Arrays.stream(item.getOrderSaleIds().split(",")))
                .map(String::trim)
                .distinct()
                .collect(Collectors.joining(","));
        String orderItemSaleIds2 = list_items.stream()
                .filter(item -> !StrUtil.isEmptyIfStr(item.getOrderItemSaleIds()))
                .flatMap(item -> Arrays.stream(item.getOrderItemSaleIds().split(",")))
                .map(String::trim)
                .distinct()
                .collect(Collectors.joining(","));
        return new Pair<>(orderSaleIds2, orderItemSaleIds2);
    }

    @Override
    public Pair<String, String> getPairPtPtmIds(List<OrderItemPurchase> list) {
        String ptmIds = list.stream().filter(item -> !StrUtil.isEmptyIfStr(item.getPtmIds()))
                .flatMap(item -> Arrays.stream(item.getPtmIds().split(",")))
                .distinct()
                .collect(Collectors.joining(","));

        if (!StrUtil.isEmptyIfStr(ptmIds)){
            return new Pair<>(ptmIds,"");
        }
        String  ptIds = list.stream().filter(item -> !StrUtil.isEmptyIfStr(item.getPtIds()))
                .flatMap(item -> Arrays.stream(item.getPtIds().split(",")))
                .distinct()
                .collect(Collectors.joining(","));
        return new Pair<>(ptmIds,ptIds);
    }


}




























