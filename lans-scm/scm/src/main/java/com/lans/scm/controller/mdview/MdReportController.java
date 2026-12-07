package com.lans.scm.controller.mdview;


import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.InventoryFlowType;
import com.lans.scm.common.OrderType;
import com.lans.scm.json.InventoryItemReportPojo;
import com.lans.scm.json.OrderActualPojo;
import com.lans.scm.json.SupplierReport;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderItemUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/md/report/")
public class MdReportController {
    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    InventoryFlowService inventoryFlowService;
    @Autowired
    InventoryItemsService inventoryItemsService;

    @GetMapping("listSupplier")
    public Result listSupplier(@DateTimeFormat(pattern = "yyyy-MM-dd") String startTime,
                               @DateTimeFormat(pattern = "yyyy-MM-dd") String endTime,
                               String supplierName) {
        List<Order> list_result = new ArrayList<>();

        //厨师长
        User user = LansTools.getUser();
        LambdaQueryWrapper<Order> queryWrapper = new LambdaQueryWrapper<Order>()
                .eq(Order::getMdId, user.getMdId())
//                .eq(Order::getType, OrderType.CGYS)
//                .eq(Order::getType, OrderType.YS)
                .isNotNull(Order::getYsTime)
                .orderByDesc(Order::getId);
        if (ObjectUtil.isNotEmpty(startTime) && ObjectUtil.isNotEmpty(endTime)) {
            //格式化时间
            if (!startTime.contains(" ")) {
                startTime = startTime + " 00:00:00";
            }
            if (!endTime.contains(" ")) {
                endTime = endTime + " 23:59:59";
            }

            if (startTime.equals(endTime)) {
                queryWrapper.like(Order::getYsTime, startTime); //包含即可
            } else {
                queryWrapper.ge(Order::getYsTime, startTime);
                queryWrapper.le(Order::getYsTime, endTime);
            }
        }
        if (!StrUtil.isEmptyIfStr(supplierName)) {
            queryWrapper.like(Order::getSupplierName, supplierName);
        }


        List<Order> list_orders = orderService.list(queryWrapper);

        //使用list_result进行虚拟构建
        Map<Integer, List<Order>> map_supplier_list_orders = list_orders.stream().collect(Collectors.groupingBy(Order::getSupplierId));
        BigDecimal total_actual_sum = new BigDecimal("0");
        BigDecimal total_order_sum = new BigDecimal("0");
        for (Map.Entry<Integer, List<Order>> entry : map_supplier_list_orders.entrySet()) {
            Integer supplierId = entry.getKey();
            List<Order> list_orders_supplier = entry.getValue();
            Order order_first = list_orders_supplier.get(0);

            //1.详单
            List<Long> list_order_ids = list_orders_supplier.stream().map(Order::getId).toList();
            List<OrderItem> list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>().in(OrderItem::getOrderId, list_order_ids));
            //详细
            HashSet<Integer> set_count = new HashSet<>();//货物品类
            BigDecimal order_sum = new BigDecimal("0.00");//订货金额
            BigDecimal actual_sum = new BigDecimal("0.00");//验收金额
            for (OrderItem item : list_items) {
                set_count.add(item.getGoodsId());
                BigDecimal item_actualSum = OrderItemUtils.getItemActualSum(item);
                BigDecimal item_orderSum = OrderItemUtils.getItemOrderSumWithRatio(item);
                order_sum  =order_sum.add(item_orderSum);
                actual_sum  =actual_sum.add(item_actualSum);
            }

            total_actual_sum = total_actual_sum.add(actual_sum);
            total_order_sum = total_order_sum.add(order_sum);


            order_first.setSum(order_sum.setScale(2, RoundingMode.HALF_UP).toPlainString());
            order_first.setActualSum(actual_sum.setScale(2, RoundingMode.HALF_UP).toPlainString());
            order_first.setCount(""+set_count.size());
            order_first.setPlaceOrderCount(list_orders_supplier.size());
            list_result.add(order_first);

        };

        //占比计算
        for (Order order : list_result) {
            if (total_actual_sum.doubleValue() != 0) {
                BigDecimal bg_zb = new BigDecimal(order.getActualSum()).divide(total_actual_sum, 3, RoundingMode.HALF_UP);
                order.setPercentActualSum(bg_zb.toPlainString());
            } else {
                order.setPercentActualSum("0.00");
            }
        }

        return Result.success(list_result);
    }


    @GetMapping("getSuppliersReport")
    public Result getSuppliersReport(String startDate,String endDate,String supplierIds) {
        User user = LansTools.getUser();
        endDate = endDate + " 23:59:59";

        LambdaQueryWrapper<Order> queryWrapper = new LambdaQueryWrapper<Order>()
                .eq(Order::getMdId, user.getMdId())
//                .eq(Order::getType, OrderType.CGYS)
//                .eq(Order::getType, OrderType.YS)
                .isNotNull(Order::getYsTime)
                .ge(Order::getPlainTime, startDate)
                .le(Order::getPlainTime, endDate)
                .inSql(Order::getSupplierId,supplierIds);


        List<Order> list_orders = orderService.list(queryWrapper);
        if (list_orders.isEmpty()){
            return Result.success();
        }
        List<Long> list_order_ids = list_orders.stream().map(Order::getId).toList();

        List<OrderItem> list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                .in(OrderItem::getOrderId, list_order_ids));

        ArrayList<OrderItem> list_result = new ArrayList<>();
        //详单转换
        BigDecimal orderlTotalMoney = new BigDecimal("0");
        BigDecimal actualTotalMoney = new BigDecimal("0");


        Map<Integer, List<OrderItem>> map_goodsId_list_items = list_items.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));
        for (List<OrderItem> list_goodsId_items : map_goodsId_list_items.values()) {
            OrderItem item_first = list_goodsId_items.get(0);
            //1.计算金额
            OrderActualPojo pojo = orderItemService.calOrderAndActualCountAndMoney(list_goodsId_items);
            //2.计算总量

            BigDecimal bg_actualMoney = pojo.getActualMoney();
            BigDecimal bg_actualCount = pojo.getActualCount();
            BigDecimal bg_orderMoney = pojo.getOrderMoney();
            BigDecimal bg_orderCount = pojo.getOrderCount();

            item_first.setActualCount(bg_actualCount.setScale(2, RoundingMode.HALF_UP).toPlainString());
            item_first.setActualSum(bg_actualMoney.setScale(2, RoundingMode.HALF_UP).toPlainString());

            //计算验收均价
            if (bg_actualCount.compareTo(BigDecimal.ZERO) > 0){
                BigDecimal averyagePrice = bg_actualMoney.divide(bg_actualCount, 2, RoundingMode.HALF_UP);
                item_first.setAveragePrice(averyagePrice);
            }else{
                item_first.setAveragePrice(new BigDecimal("0.00"));
            }

            item_first.setSum(bg_orderMoney.setScale(2, RoundingMode.HALF_UP).toPlainString());//订货金额
            item_first.setOrderCount(bg_orderCount.setScale(2, RoundingMode.HALF_UP).toPlainString());//订货数量
            actualTotalMoney = actualTotalMoney.add(new BigDecimal(item_first.getActualSum()));
            orderlTotalMoney = orderlTotalMoney.add(new BigDecimal(item_first.getSum()));

            list_result.add(item_first);

        }

        //通过验收金额计算占比
        for (OrderItem item : list_result) {
            if (new BigDecimal(item.getActualSum()).compareTo(BigDecimal.ZERO) > 0 ) {
                BigDecimal bg_zb =   actualTotalMoney.divide(new BigDecimal(item.getActualSum()), 3, RoundingMode.HALF_UP);
                item.setPercentActualSum(bg_zb.toPlainString());
            } else {
                item.setPercentActualSum("0.00");
            }

        }



        List<Integer> list_supplierId = list_items.stream().map(OrderItem::getSupplierId).distinct().toList();
        List<Supplier> list_suppliers = supplierService.list(new LambdaQueryWrapper<Supplier>()
                .in(Supplier::getId, list_supplierId));
        String str_supplierNames = list_suppliers.stream().map(Supplier::getSupplierName).collect(Collectors.joining(","));

        //构建报告
        SupplierReport report = new SupplierReport();
        report.setCount(map_goodsId_list_items.size());

        report.setMoney(actualTotalMoney.setScale(2, RoundingMode.HALF_UP).toPlainString());
        report.setOrderMoney(orderlTotalMoney.setScale(2, RoundingMode.HALF_UP).toPlainString());

        report.setList_items(list_result);
        report.setSupplierName2(str_supplierNames);

        return Result.success(report);

    }


    @GetMapping("listGoodsReport")
    public Result listGoodsReport(String startTime, String endTime, String goodsName, String supplierName) {
        User user = LansTools.getUser();
        List<OrderItem> list_result = new ArrayList<>();
        endTime = endTime + " 23:59:59";
        LambdaQueryWrapper<OrderItem> queryWrapper = new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getMdId, user.getMdId())
//                .eq(OrderItem::getOrderType, OrderType.CGYS)
//                .eq(OrderItem::getOrderType, OrderType.YS)
                .isNotNull(OrderItem::getYsTime)
                .ge(OrderItem::getPlainTime, startTime)
                .le(OrderItem::getPlainTime, endTime);
        if (!StrUtil.isEmptyIfStr(goodsName)) {
            queryWrapper.like(OrderItem::getGoodsName, goodsName);
        }
        if (!StrUtil.isEmptyIfStr(supplierName)) {
            List<Supplier> list_suppliers = supplierService.list(new LambdaQueryWrapper<Supplier>().like(Supplier::getSupplierName, supplierName));
            if (!list_suppliers.isEmpty()) {
                List<Integer> list_supplier_ids = list_suppliers.stream().map(Supplier::getId).toList();
                queryWrapper.in(OrderItem::getSupplierId2, list_supplier_ids);
            } else { //如果供应商就没有--那么直接返回空即可
                return Result.success(list_result);
            }
        }
        List<OrderItem> list = orderItemService.list(queryWrapper);
        //1.进行合并分组
        Map<Integer, List<OrderItem>> map_goodsId_list = list.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));
        BigDecimal total_actual_sum = new BigDecimal("0");
        BigDecimal total_order_sum = new BigDecimal("0");
        for (List<OrderItem> list_items : map_goodsId_list.values()) {
            OrderItem item_first = list_items.get(0);

            String sub_ids = list_items.stream().map(item -> item.getId() + "").collect(Collectors.joining(","));
            item_first.setSubids(sub_ids);
            BigDecimal item_total_order_count = new BigDecimal("0");
            BigDecimal item_total_actual_count = new BigDecimal("0");
            BigDecimal item_order_sum = new BigDecimal("0");
            BigDecimal item_actual_sum = new BigDecimal("0");
            for (OrderItem item : list_items) {
                //1.计算订货量
                item_total_order_count = item_total_order_count.add(OrderItemUtils.getItemOrderCountWithRatio(item));
                //2.计算验收量
                if (!StrUtil.isEmptyIfStr(item.getActualCount())) {
                    item_total_actual_count = item_total_actual_count.add(new BigDecimal(item.getActualCount()));
                }
                //3.计算订货金额
                item_order_sum = item_order_sum.add(OrderItemUtils.getItemOrderSumWithRatio(item));
                //4.计算验收金额
                item_actual_sum = item_actual_sum.add(OrderItemUtils.getItemActualSum(item));
            }

            //1.总量计算---金额
            total_actual_sum = total_actual_sum.add(item_actual_sum);
            total_order_sum = total_order_sum.add(item_order_sum);

            //构建数据
            item_first.setOrderCount(item_total_order_count.toPlainString());
            item_first.setActualCount(item_total_actual_count.toPlainString());
            item_first.setActualSum(item_actual_sum.setScale(2, RoundingMode.HALF_UP).toPlainString());
            item_first.setSum(item_order_sum.toPlainString());
            item_first.setPlaceOrderCount(list_items.size());
            //计算均价
            if (item_total_actual_count.compareTo(BigDecimal.ZERO)> 0){
                BigDecimal avaPrice = item_actual_sum.divide(item_total_actual_count, 2, RoundingMode.HALF_UP);
                item_first.setAveragePrice(avaPrice);
            }else{
                item_first.setAveragePrice(BigDecimal.ZERO);
            }
            list_result.add(item_first);
        }

        //通过验收金额计算占比
        for (OrderItem item : list_result) {
            if (new BigDecimal(item.getActualSum()).compareTo(BigDecimal.ZERO) > 0 ) {
                BigDecimal bg_zb =   total_actual_sum.divide(new BigDecimal(item.getActualSum()), 3, RoundingMode.HALF_UP);
                item.setPercentActualSum(bg_zb.toPlainString());
            } else {
                item.setPercentActualSum("0.00");
            }

        }
        ;
        return Result.success(list_result);
    }


    @GetMapping("getGoodsDetail")
    public Result getGoodsDetail(String itemIds) {
        List<OrderItem> list = orderItemService.list(new LambdaQueryWrapper<OrderItem>().inSql(OrderItem::getId, itemIds));
        BigDecimal total_actual_sum = new BigDecimal("0");
        for (OrderItem item : list) {


//            Supplier supplier;
//            if (item.getSupplierId2() > 0) {
//                supplier = supplierService.getById(item.getSupplierId2());
//            } else {
//                supplier = supplierService.getById(item.getSupplierId());
//            }
//            if (supplier != null) {
//                item.setSupplierName2(supplier.getSupplierName());
//            }
            Supplier    supplier = supplierService.getById(item.getSupplierId());
            item.setSupplierName(supplier.getSupplierName());


            //计算金额
            BigDecimal itemActualSum = OrderItemUtils.getItemActualSum(item);
            item.setActualSum(itemActualSum.setScale(2, RoundingMode.HALF_UP).toPlainString());

            BigDecimal itemOrderSum = OrderItemUtils.getItemOrderSumWithRatio(item);
            item.setSum(itemOrderSum.setScale(2, RoundingMode.HALF_UP).toPlainString());


            total_actual_sum = total_actual_sum.add(itemActualSum);
        }
        //2.计算占比
        for (OrderItem item : list) {
            if (total_actual_sum.doubleValue() != 0) {
                BigDecimal bg_zb = new BigDecimal(item.getActualSum()).divide(total_actual_sum, 3, RoundingMode.HALF_UP);
                item.setPercentActualSum(bg_zb.toPlainString());
            } else {
                item.setPercentActualSum("0.00");
            }
        }
        ;
        return Result.success(list);
    }


    @GetMapping("getInventoryCollReport")
    public Result getInventoryCollReport(String startTime, String endTime, String goodsName) {
        //门店只有一个仓库
        ArrayList<InventoryItemReportPojo> list_result = new ArrayList<>();
        User user = LansTools.getUser();
        endTime = endTime + " 23:59:59";
        //在此处是含有日配货品的
        LambdaQueryWrapper<InventoryFlow> queryWrapper = new LambdaQueryWrapper<InventoryFlow>()
                .ge(InventoryFlow::getCreateTime, startTime)
                .eq(InventoryFlow::isDaycare, false)//不显示日配的
                .le(InventoryFlow::getCreateTime, endTime)
                .eq(InventoryFlow::getDeptId, user.getMdId());
        //因为后面涉及到仓库周转率计算--所以在这里不要使用排序了----否则后面还得恢复顺序才可以
//                .orderByDesc(InventoryItemDetail::getId);
        if (!StrUtil.isEmptyIfStr(goodsName)) {
            queryWrapper.like(InventoryFlow::getGoodsName, goodsName);
        }
        List<InventoryFlow> list = inventoryFlowService.list(queryWrapper);
        Map<Long, List<InventoryFlow>> map_goodsId_list = list.stream().collect(Collectors.groupingBy(InventoryFlow::getGoodsId));
        for (List<InventoryFlow> list_goodsId_items : map_goodsId_list.values()) {
            //第一条
            InventoryFlow first_detail = list_goodsId_items.get(0);
            //最后一条
            InventoryFlow last_detail = list_goodsId_items.get(list_goodsId_items.size() - 1);

            InventoryItemReportPojo pojo = new InventoryItemReportPojo();
            //1.基本属性
            pojo.setGoodsName(first_detail.getGoodsName());
            pojo.setGoodsSpec(first_detail.getGoodsSpec());
            pojo.setGoodsUnit(first_detail.getGoodsUnit());
            //2.验收入库量计算
            BigDecimal bg_count_ysrk = new BigDecimal("0"); //验收入库
            BigDecimal bg_count_pick = new BigDecimal("0");//领料出库
            BigDecimal bg_pd_count_add = new BigDecimal("0");//盘盈
            BigDecimal bg_pd_count_sub = new BigDecimal("0");//盘亏
            BigDecimal bg_tuihuo_count = new BigDecimal("0");//退货
            BigDecimal bg_outbound_money = new BigDecimal("0");//出库金额

            for (InventoryFlow detail : list_goodsId_items) {
                if (detail.getType() == InventoryFlowType.YSRK) {
                    bg_count_ysrk = bg_count_ysrk.add(new BigDecimal(detail.getCount()));
                } else if (detail.getType() == InventoryFlowType.PICK) {
                    bg_count_pick = bg_count_pick.add(new BigDecimal(detail.getCount()));
                    //单个货品的出库金额
                    BigDecimal bg_item_money = new BigDecimal(detail.getCount()).multiply(new BigDecimal(detail.getPrice()));
                    bg_outbound_money = bg_outbound_money.add(bg_item_money);
                } else if (detail.getType() == InventoryFlowType.TUIHUO) {
                    bg_tuihuo_count = bg_tuihuo_count.add(new BigDecimal(detail.getCount()));
                    //单个货品的退货金额
//                    BigDecimal bg_item_money = new BigDecimal(detail.getCount()).multiply(new BigDecimal(detail.getPrice()));
                    //退货了---进货金额需要减掉
//                    bg_outbound_money = bg_outbound_money.add(bg_item_money);
                } else if (detail.getType() == InventoryFlowType.PD) {
                    //需要判断是盘盈还是盘亏
                    BigDecimal bg_dex_pd_count = new BigDecimal(detail.getAfterStoreCount()).subtract(new BigDecimal(detail.getBeforeStoreCount()));
                    if (bg_dex_pd_count.floatValue() > 0) {//盘盈
                        bg_pd_count_add = bg_pd_count_add.add(bg_dex_pd_count);
                    } else {//盘亏
                        bg_pd_count_sub = bg_pd_count_sub.add(bg_dex_pd_count);
                    }
                }
            }

            //3.设置数量
            pojo.setCount_store(last_detail.getAfterStoreCount()); //当前时间节点的数量
            if (bg_count_ysrk.floatValue() != 0) {
                pojo.setCount_ysrk(bg_count_ysrk.setScale(2, RoundingMode.HALF_UP).toPlainString());
            }
            if (bg_count_pick.floatValue() != 0) {
                pojo.setCount_pick(bg_count_pick.setScale(2, RoundingMode.HALF_UP).toPlainString());
            }
            if (bg_pd_count_add.floatValue() != 0) {

                pojo.setCount_pd_add(bg_pd_count_add.setScale(2, RoundingMode.HALF_UP).toPlainString());
            }
            if (bg_pd_count_sub.floatValue() != 0) {
                pojo.setCount_pd_sub(bg_pd_count_sub.setScale(2, RoundingMode.HALF_UP).toPlainString());
            }
            if (bg_tuihuo_count.floatValue() != 0) {
                pojo.setCount_tuihuo(bg_tuihuo_count.setScale(2, RoundingMode.HALF_UP).toPlainString());
            }
            //3.1计算仓库周转率------仓库周转率 = 累计出库金额 / ((期初金额+期末金额)/2)
            //期初金额
            BigDecimal bg_first_money = new BigDecimal(first_detail.getBeforeStoreCount()).multiply(new BigDecimal(first_detail.getBeforeCostPrice()));
            //期末金额
            BigDecimal bg_last_money = new BigDecimal(last_detail.getAfterStoreCount()).multiply(new BigDecimal(last_detail.getAfterCostPrice()));
            //(期初金额+期末金额)/2
            BigDecimal bg_low = bg_first_money.add(bg_last_money).divide(new BigDecimal("2"), RoundingMode.HALF_UP);
            if (bg_low.floatValue() != 0) {
                String rate_turnover = bg_outbound_money.divide(bg_low, 2, RoundingMode.HALF_UP).toPlainString();
                pojo.setRate_turnover(rate_turnover);
            }
            list_result.add(pojo);
        }
        return Result.success(list_result);
    }
}




















