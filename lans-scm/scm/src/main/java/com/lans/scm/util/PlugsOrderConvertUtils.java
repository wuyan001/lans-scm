package com.lans.scm.util;

import com.lans.scm.bean.OrderItemPurchase;
import com.lans.scm.bean.OrderItemSale;
import com.lans.scm.bean.OrdersPurchase;
import com.lans.scm.bean.OrdersSale;
import com.lans.scm.json.mobile.OrderPlugBean;

import java.util.ArrayList;
import java.util.List;

public class PlugsOrderConvertUtils {

    public static List<OrderPlugBean> convertPurchases(List<OrdersPurchase> list) {
        ArrayList<OrderPlugBean> list_result = new ArrayList<>();
        for (OrdersPurchase order : list) {
            OrderPlugBean orderPlugBean = new OrderPlugBean();
            orderPlugBean.setId(order.getId());
            orderPlugBean.setOtherkey(order.getId());
            orderPlugBean.setOrderNo(order.getCode());
            orderPlugBean.setSupplierName(order.getSupplierName());
            orderPlugBean.setPlanReceivingTime(DateUtils.date2string2(order.getCreateTime()));
            orderPlugBean.setType(1);
            orderPlugBean.setAmount(order.getSum().toPlainString());
            orderPlugBean.setType_str("采购验收单");



            for (OrderItemPurchase item : order.getList_items()) {
                OrderPlugBean.ItemBean itemBean = new OrderPlugBean.ItemBean();
                itemBean.setId(item.getId());
                itemBean.setOtherkey(item.getId());
                itemBean.setFoodName(item.getGoodsName());
                itemBean.setOrderCount(item.getPurchaseCount().toPlainString());
                itemBean.setUnit(item.getUnit());
                itemBean.setUnitWeight(item.getUnit());
                itemBean.setOrderId(orderPlugBean.getOtherkey());//orderId
                itemBean.setFoodId(item.getGoodsId());
                itemBean.setPrice(item.getPrice().toPlainString());
                itemBean.setSpec(item.getSpec());
                itemBean.setManully_update_weight(false);//移动端---保存按钮和手动保存按钮时互斥的
                orderPlugBean.getItems().add(itemBean);
            }
            list_result.add(orderPlugBean);
        }
        return list_result;
    }


    public static List<OrderPlugBean> convertSales(List<OrdersSale> list) {
        ArrayList<OrderPlugBean> list_result = new ArrayList<>();
        for (OrdersSale order : list) {
            OrderPlugBean orderPlugBean = new OrderPlugBean();
            orderPlugBean.setId(order.getId());
            orderPlugBean.setOtherkey(order.getId());
            orderPlugBean.setOrderNo(order.getCode());
            orderPlugBean.setSupplierName(order.getMdName());
            orderPlugBean.setPlanReceivingTime(DateUtils.date2string2(order.getCreateTime()));
            orderPlugBean.setType(2);
            orderPlugBean.setAmount(order.getSum().toPlainString());
            orderPlugBean.setType_str("销售订单");



            for (OrderItemSale item : order.getList_items()) {
                OrderPlugBean.ItemBean itemBean = new OrderPlugBean.ItemBean();
                itemBean.setId(item.getId());
                itemBean.setOtherkey(item.getId());
                itemBean.setFoodName(item.getGoodsName());
                itemBean.setOrderCount(item.getOrderCount().toPlainString());
                itemBean.setUnit(item.getGoodsUnit());
                itemBean.setUnitWeight(item.getGoodsUnit());
                itemBean.setOrderId(orderPlugBean.getOtherkey());//orderId
                itemBean.setFoodId(item.getGoodsId());
                itemBean.setPrice(item.getPrice().toPlainString());
                itemBean.setSpec(item.getGoodsSpec());
                itemBean.setManully_update_weight(false);//移动端---保存按钮和手动保存按钮时互斥的
                orderPlugBean.getItems().add(itemBean);
            }
            list_result.add(orderPlugBean);
        }

        return list_result;
    }
}
