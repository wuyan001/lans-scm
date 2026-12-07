package com.lans.scm.controller.purchase;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.OrderExecuteState;
import com.lans.scm.common.PurchaseType;
import com.lans.scm.common.SupplierType;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderPurchaseState;
import com.lans.scm.util.OrderSaleState;
import com.lans.scm.util.Result;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@RestController
@RequestMapping("sg")
public class OrderSgPurchaseController {
    @Autowired
    OrdersPurchaseService ordersPurchaseService;
    @Autowired
    OrderItemPurchaseService orderItemPurchaseService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    private OrdersSaleService ordersSaleService;
    @Autowired
    SupplierGoodsService supplierGoodsService;

    @GetMapping("/list")
    public Result list(int currentPage, int pageSize, LocalDate startDate, LocalDate endDate) {
        LocalDate endDate2 = endDate.plusDays(1);//手动增加一天---因为createtime是datetime格式
        LambdaQueryWrapper<OrdersPurchase> wrapper = new LambdaQueryWrapper<OrdersPurchase>().eq(OrdersPurchase::getEnterpriseId, LansTools.getEnterPriseId())
                .between(OrdersPurchase::getCreateTime, startDate, endDate2)
                .eq(OrdersPurchase::getType, PurchaseType.request)
                .orderByDesc(OrdersPurchase::getCreateTime);//获取采购订单


        Page<OrdersPurchase> page = ordersPurchaseService.page(new Page<>(currentPage, pageSize), wrapper);
        //单据状态---也可参考orderpurchasecontroller中list的方式
        page.getRecords().forEach(order_sg -> {
            String state = "未执行";
            if (!StrUtil.isEmptyIfStr(order_sg.getConvertNextOrderTime())){

                state = "采购订单";
                //是否入库了呢
                //找到他拆分成的采购订单---看这些采购订单是否都有转换时间了呢
//                List<OrdersPurchase> list_order_cg = ordersPurchaseService.lambdaQuery().eq(OrdersPurchase::getType, PurchaseType.order)
//                        .apply("find_in_set({0},pids) > 0", order_sg.getId()).list();
//                long count_order_rk = list_order_cg.stream().filter(item -> !StrUtil.isEmptyIfStr(item.getConvertNextOrderTime())).count();
//                if (count_order_rk == 0){
//                    state = "已采购未入库";
//                }else if (count_order_rk == list_order_cg.size()){
//                    state = "已采购已入库";
//                }else{
//                    state="部分入库";
//                }
            }

            order_sg.setPurchaseState(state);


            //1.需要设置来源单据号
            String orderSaleCodes = ordersPurchaseService.getFromOrderCodes(order_sg);
            order_sg.setFromCodes(orderSaleCodes);

        });
        return Result.success(page);
    }
    @GetMapping("/getWidthItemsById")
    public Result getWidthItemsById(int orderId){
        OrdersPurchase order = ordersPurchaseService.getById(orderId);
        List<OrderItemPurchase> list = orderItemPurchaseService.lambdaQuery().eq(OrderItemPurchase::getOrderId, orderId).list();
        order.setList_items( list);
        return  Result.success(order);

    }
    @GetMapping("/getItemsByOrderIds")
    public Result getItemsByOrderIds(String orderIds){
        //获取申购详单
        List<OrderItemPurchase> list = orderItemPurchaseService.lambdaQuery()
                .inSql(OrderItemPurchase::getOrderId, orderIds)
                .eq(OrderItemPurchase::getType, PurchaseType.request).list();

        //2.进行合并---依据货品进行合并
        Map<Integer, List<OrderItemPurchase>> map_goodsId_list = list.stream().collect(Collectors.groupingBy(OrderItemPurchase::getGoodsId));
        ArrayList<OrderItemPurchase> list_result = new ArrayList<>();
        for (Map.Entry<Integer, List<OrderItemPurchase>> entry : map_goodsId_list.entrySet()) {
            Integer goodsId = entry.getKey();
            List<OrderItemPurchase> list_goods_purchase = entry.getValue();

            OrderItemPurchase item_purchase_first = list_goods_purchase.get(0);
            //考本一下
            OrderItemPurchase item_copy = new OrderItemPurchase();
            BeanUtils.copyProperties(item_purchase_first, item_copy,"id");
            //1.计算所属供应商----走的总部供应商
            List<SupplierGoods> list_zb_suppliers = supplierGoodsService.listSuppliersByGoodsIdAndSupplierType(goodsId, SupplierType.ZB);
            if (!list_zb_suppliers.isEmpty()) {
                SupplierGoods supplierGoods = list_zb_suppliers.get(0);

                item_copy.setSupplierId(supplierGoods.getSupplierid());
                item_copy.setSupplierName(supplierGoods.getSupplierName());
                String price = supplierGoods.getGoodsPrice();
                if (!StrUtil.isEmptyIfStr(price)){
                    item_copy.setPrice(new BigDecimal(price));
                }
                Supplier supplier = supplierService.getById(supplierGoods.getSupplierid());
                item_copy.setMobile(supplier.getMobile());

            }


            BigDecimal total_count_purchase = new BigDecimal("0");
            BigDecimal total_count_zy = new BigDecimal("0");
            BigDecimal total_count_require = new BigDecimal("0");

            //orderSaleIds , orderItemSaleIds
            ArrayList<String> list_orderSale_ids = new ArrayList<>();
            ArrayList<String> list_orderSale_item_ids = new ArrayList<>();
            ArrayList<String> list_orderSale_item_zy_ids = new ArrayList<>();
            ArrayList<String> list_md_order_item_ids = new ArrayList<>();

            ArrayList<String> list_ptIds = new ArrayList<>();
            ArrayList<String> list_ptmIds = new ArrayList<>();
//            ArrayList<String> list_sg_ids = new ArrayList<>();
            //ptmIds,ptIds


            for (OrderItemPurchase itemPurchase : list_goods_purchase) {
                total_count_purchase = total_count_purchase.add(itemPurchase.getPurchaseCount());
                total_count_zy = total_count_zy.add(itemPurchase.getZyCount());
                total_count_require = total_count_require.add(itemPurchase.getRequireCount());
                if (!StrUtil.isEmptyIfStr(itemPurchase.getOrderSaleIds())){
                    list_orderSale_ids.addAll(List.of(itemPurchase.getOrderSaleIds().split(",")));
                    list_orderSale_item_ids.addAll(List.of(itemPurchase.getOrderItemSaleIds().split(",")));
                }
                if (!StrUtil.isEmptyIfStr(itemPurchase.getFromMdOrderItemIds())){
                    list_md_order_item_ids.addAll(List.of(itemPurchase.getFromMdOrderItemIds().split(",")));
                }
                if (!StrUtil.isEmptyIfStr(itemPurchase.getOrderItemSaleIdsZy())){
                    list_orderSale_item_zy_ids.addAll(List.of(itemPurchase.getOrderItemSaleIdsZy().split(",")));
                }
                if (!StrUtil.isEmptyIfStr(itemPurchase.getPtIds())){
                    list_ptIds.addAll(List.of(itemPurchase.getPtIds().split(",")));
                }
                if (!StrUtil.isEmptyIfStr(itemPurchase.getPtmIds())){
                    list_ptmIds.addAll(List.of(itemPurchase.getPtmIds().split(",")));
                }
//                list_sg_ids.add(itemPurchase.getOrderId()+"");
            }
            //采购量
            item_copy.setPurchaseCount(total_count_purchase);
            //计算采购金额
            if (item_copy.getPrice() != null){
                BigDecimal sum = item_copy.getPrice().multiply(total_count_purchase);
                item_copy.setSum(sum);
            }
            //占用量
            item_copy.setZyCount(total_count_zy);

            //关联id
            String orderSaleIds = list_orderSale_ids.stream().distinct().collect(Collectors.joining(","));
            String orderSaleItemIds = list_orderSale_item_ids.stream().distinct().collect(Collectors.joining(","));
            String orderSaleItemZyIds = list_orderSale_item_zy_ids.stream().distinct().collect(Collectors.joining(","));
            String ptIds= list_ptIds.stream().distinct().collect(Collectors.joining(","));
            String ptmIds = list_ptmIds.stream().distinct().collect(Collectors.joining(","));
            String fromMdOrderItemIds = list_md_order_item_ids.stream().distinct().collect(Collectors.joining(","));

            item_copy.setOrderSaleIds(orderSaleIds);
            item_copy.setOrderItemSaleIds(orderSaleItemIds);
            item_copy.setOrderItemSaleIdsZy(orderSaleItemZyIds);
            item_copy.setFromMdOrderItemIds(fromMdOrderItemIds);

            item_copy.setPtIds(ptIds);
            item_copy.setPtmIds(ptmIds);
            item_copy.setList_children(list_goods_purchase);

            list_result.add(item_copy);
        }

        return  Result.success(list_result);

    }
//    @GetMapping("/getItemsByOrderIds2")
//    public Result getItemsByOrderIds2(String orderIds){
//         if (!StrUtil.isEmptyIfStr(orderIds)){
//             List<OrderItemPurchase> list = orderItemPurchaseService.lambdaQuery()
//                     .inSql(OrderItemPurchase::getOrderId, orderIds)
////                     .isNull(OrderItemPurchase::getChildrenPurchaseItemId)//下发采购的不要
//                     .eq(OrderItemPurchase::getType, PurchaseType.request).list();
//             //需要携带上供应商
//             for (OrderItemPurchase item_purchase : list) {
//                 //1.计算所属供应商----走的总部供应商
////                 List<Supplier> list_zb_suppliers = supplierService.listZbSupplierByGoodsId(item_purchase.getGoodsId());
//                 List<SupplierGoods> list_zb_suppliers = supplierGoodsService.listSuppliersByGoodsIdAndSupplierType(item_purchase.getGoodsId(), SupplierType.ZB);
//
//                 if (!list_zb_suppliers.isEmpty()) {
//                     SupplierGoods supplierGoods = list_zb_suppliers.get(0);
//
//                     item_purchase.setSupplierId(supplierGoods.getSupplierid());
//                     item_purchase.setSupplierName(supplierGoods.getSupplierName());
//                     String price = supplierGoods.getGoodsPrice();
//                     if (!StrUtil.isEmptyIfStr(price)){
//                         item_purchase.setPrice(new BigDecimal(price));
//                     }
//                     Supplier supplier = supplierService.getById(supplierGoods.getSupplierid());
//                     item_purchase.setMobile(supplier.getMobile());
//                     //计算采购金额
//                     BigDecimal sum = item_purchase.getPrice().multiply(item_purchase.getPurchaseCount());
//                     item_purchase.setSum(sum);
//                 }
//             }
//             return  Result.success(list);
//         }else{
//             return  Result.error("单据ID不可为空");
//         }
//
//    }
}
