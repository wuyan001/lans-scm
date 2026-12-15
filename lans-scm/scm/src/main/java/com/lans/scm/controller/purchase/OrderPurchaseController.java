package com.lans.scm.controller.purchase;


import cn.hutool.core.lang.Pair;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.*;
import com.lans.scm.service.*;
import com.lans.scm.util.*;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/orderPurchase")
public class OrderPurchaseController {
    @Autowired
    OrdersPurchaseService ordersPurchaseService;
    @Autowired
    OrderItemPurchaseService orderItemPurchaseService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    SupplierTypeService supplierTypeService;
    @Autowired
    DeptService deptService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    OrderItemSaleService orderItemSaleService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    OrderItemPurchaseDetailService orderItemPurchaseDetailService;


    @GetMapping("/list")
    public Result list(int currentPage, int pageSize, LocalDate startDate, LocalDate endDate, int purchaseType,
                       @RequestParam(required = false) Integer payState) {
        LocalDate endDate2 = endDate.plusDays(1);//手动增加一天---因为createtime是datetime格式
        LambdaQueryWrapper<OrdersPurchase> wrapper = new LambdaQueryWrapper<OrdersPurchase>().eq(OrdersPurchase::getEnterpriseId, LansTools.getEnterPriseId())
                .between(OrdersPurchase::getCreateTime, startDate, endDate2)
                .eq(OrdersPurchase::getType, PurchaseType.order)
                .orderByDesc(OrdersPurchase::getCreateTime);//获取采购订单
//                .isNotNull(OrdersPurchase::getSupplierId);//已有设置有供应商id的才是采购单---否则是采购申请单

        if (purchaseType == 1) { //全部

        } else if (purchaseType == 5) {//未执行
            wrapper.isNull(OrdersPurchase::getConvertNextOrderTime);
        } else if (purchaseType == 6) {//已生成采购验收单
            wrapper.isNotNull(OrdersPurchase::getConvertNextOrderTime);
        }
        //付款状态过滤:0未付款,1部分付款,2已付款;空为全部
        if (payState != null) {
            wrapper.eq(OrdersPurchase::getPayState, payState);
        }


        Page<OrdersPurchase> page = ordersPurchaseService.page(new Page<>(currentPage, pageSize), wrapper);

        page.getRecords().forEach(order -> {

            String purchaseRukuType = OrderPurchaseState.getPurchaseState(order);
            order.setPurchaseState(purchaseRukuType);


            //1.需要设置来源单据号
            String orderSaleCodes = ordersPurchaseService.getFromOrderCodes(order);
            order.setFromCodes(orderSaleCodes);
        });
        return Result.success(page);
    }

    @GetMapping("/pageSupplier")
    public Result pageSupplier(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                               @RequestParam(name = "pageSize", defaultValue = "10") Long pageSize,
                               String supplierName, Integer supplierTypeId) {
        LambdaQueryWrapper<Supplier> queryWrapper = new LambdaQueryWrapper<Supplier>()
                .eq(Supplier::getEnterpriseId, LansTools.getEnterPriseId())
                .orderByDesc(Supplier::getId);//倒序
        if (StrUtil.isNotEmpty(supplierName)) { //名称或者简拼
            queryWrapper.like(Supplier::getSupplierName, supplierName);
        }

        if (ObjectUtil.isNotEmpty(supplierTypeId)) {
            List<Integer> list_supplierTypeIds = new ArrayList<>();
            querySupplierTypeId(supplierTypeId, list_supplierTypeIds);
            queryWrapper.in(Supplier::getSupplierTypeId, list_supplierTypeIds);

        }

        Page<Supplier> page = supplierService.page(new Page<>(currentPage, pageSize), queryWrapper);
        page.getRecords().forEach(supplier -> {

            //2.定义类别
            SupplierTypes supplierType = supplierTypeService.getById(supplier.getSupplierTypeId());
            if (supplierType != null) {
                supplier.setSupplierTypeName(supplierType.getName());
            }
        });
        return Result.success(page);
    }


    private void querySupplierTypeId(Integer supplierTypeId, List<Integer> list_supplierTypeIds) {
        list_supplierTypeIds.add(supplierTypeId);
        if (supplierTypeId != 0) {
            List<Integer> list_parentIds = supplierTypeService.getIdsByParentId(supplierTypeId);
            list_parentIds.forEach(item -> {
                querySupplierTypeId(item, list_supplierTypeIds);
            });
        }
    }


    @GetMapping("/listRequest")
    public Result listRequest(@RequestParam(value = "startDate", required = false) LocalDate startDate, @RequestParam(value = "endDate", required = false) LocalDate endDate) {

        LambdaQueryWrapper<OrdersPurchase> queryWrapper = new LambdaQueryWrapper<OrdersPurchase>()
                .eq(OrdersPurchase::getEnterpriseId, LansTools.getEnterPriseId())
                .eq(OrdersPurchase::getType, PurchaseType.request)//采购申请单
                .isNull(OrdersPurchase::getConvertNextOrderTime);//没有转成采购订单才可以
        if (startDate != null && endDate != null) {
            LocalDate endDate2 = endDate.plusDays(1);
            queryWrapper.between(OrdersPurchase::getCreateTime, startDate, endDate2);
        }

        List<OrdersPurchase> list = ordersPurchaseService.list(queryWrapper);

        for (OrdersPurchase order : list) {
            List<OrderItemPurchase> list_items = orderItemPurchaseService.lambdaQuery().eq(OrderItemPurchase::getOrderId, order.getId()).list();
            for (OrderItemPurchase item_purchase : list_items) {
                //1.计算所属供应商----走的总部供应商
//                List<Supplier> list_zb_suppliers = supplierService.listZbSupplierByGoodsId(item_purchase.getGoodsId());

                List<SupplierGoods> list_zb_suppliers = supplierGoodsService.listSuppliersByGoodsIdAndSupplierType(item_purchase.getGoodsId(), SupplierType.ZB);


                if (!list_zb_suppliers.isEmpty()) {
                    SupplierGoods supplierGoods = list_zb_suppliers.get(0);
                    item_purchase.setSupplierId(supplierGoods.getSupplierid());
                    item_purchase.setSupplierName(supplierGoods.getSupplierName());
                    Supplier supplier = supplierService.getById(supplierGoods.getSupplierid());
                    item_purchase.setMobile(supplier.getMobile());
                    if (!StrUtil.isEmptyIfStr(supplierGoods.getGoodsPrice())) {
                        item_purchase.setPrice(new BigDecimal(supplierGoods.getGoodsPrice()));
                    }
                    //计算采购金额
                    BigDecimal sum = item_purchase.getPrice().multiply(item_purchase.getPurchaseCount());
                    item_purchase.setSum(sum);
                }
            }
            order.setList_items(list_items);
        }
        return Result.success(list);
    }

    @GetMapping("/listOrder")
    public Result listOrder(@RequestParam(value = "startDate", required = false) LocalDate startDate, @RequestParam(value = "endDate", required = false) LocalDate endDate) {
        LambdaQueryWrapper<OrdersPurchase> queryWrapper = new LambdaQueryWrapper<OrdersPurchase>()
                .eq(OrdersPurchase::getEnterpriseId, LansTools.getEnterPriseId())
                .eq(OrdersPurchase::getType, PurchaseType.order)//采购订单
                .isNull(OrdersPurchase::getConvertNextOrderTime);//没有转成采购订单才可以
        if (startDate != null && endDate != null) {
            LocalDate endDate2 = endDate.plusDays(1);
            queryWrapper.between(OrdersPurchase::getCreateTime, startDate, endDate2);
        }

        List<OrdersPurchase> list = ordersPurchaseService.list(queryWrapper);
        list.forEach(order -> {
            List<OrderItemPurchase> list_items = orderItemPurchaseService.lambdaQuery().eq(OrderItemPurchase::getOrderId, order.getId()).list();
            order.setList_items(list_items);

        });
        return Result.success(list);
    }

    @PostMapping("/generatePurchaseOrder")
    @Transactional(rollbackFor = Exception.class)
    public Result generatePurchaseOrder(@RequestParam("syncGoodsPrice") boolean syncGoodsPrice, @RequestBody List<OrderItemPurchase> list_items) {
        int enterPriseId = LansTools.getEnterPriseId();
        //1.依据供应商id进行区分
        Map<Integer, List<OrderItemPurchase>> map_supplierId_list = list_items.stream().collect(Collectors.groupingBy(OrderItemPurchase::getSupplierId));
        for (Map.Entry<Integer, List<OrderItemPurchase>> entry : map_supplierId_list.entrySet()) {
            Integer supplierId = entry.getKey();
            List<OrderItemPurchase> list_supplierId_items = entry.getValue();

            //生成一个以供应商为维度的采购单
            OrdersPurchase order_purchase = new OrdersPurchase();//采购订单
            order_purchase.setCode("CGDD" + DateUtils.get_hms() + supplierId);
            order_purchase.setType(PurchaseType.order);//类型是-----采购订单
            order_purchase.setSupplierId(supplierId);
            Supplier supplier = supplierService.getById(supplierId);
            order_purchase.setSupplierName(supplier.getSupplierName());
            //2.计算总金额---上个接口已经计算过
            BigDecimal order_sum = list_supplierId_items.stream().map(OrderItemPurchase::getSum).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
            order_purchase.setSum(order_sum);

            long goods_count = list_supplierId_items.stream().map(OrderItemPurchase::getGoodsId).distinct().count();
            order_purchase.setCount((int) goods_count);
            order_purchase.setEnterpriseId(enterPriseId);
            //3.设置pids
            List<OrderItemPurchase> list_detail_purchase_items = list_supplierId_items.stream().flatMap(item -> item.getList_children().stream()).toList();
            List<Long> list_sg_orderIds = list_detail_purchase_items.stream().map(OrderItemPurchase::getOrderId).distinct().toList();
            order_purchase.setPids(StrUtil.join(",", list_sg_orderIds));
            //4.设置关联属性
            //a.销售的关联属性
            Pair<String, String> pairSaleRelaitonIds = orderItemPurchaseService.getPairSaleRelaitonIds(list_supplierId_items);
            String orderSaleIds = pairSaleRelaitonIds.getKey();
            String orderItemSaleIds = pairSaleRelaitonIds.getValue();
            order_purchase.setOrderSaleIds(orderSaleIds);
            order_purchase.setOrderItemSaleIds(orderItemSaleIds);
            //b.生产的关联属性
            Pair<String, String> pairPtmPtIds = orderItemPurchaseService.getPairPtPtmIds(list_supplierId_items);
            String ptmIds = pairPtmPtIds.getKey();
            String ptIds = pairPtmPtIds.getValue();
            order_purchase.setPtmIds(ptmIds);
            order_purchase.setPtIds(ptIds);


            order_purchase.setFromType(OrderStateUtils.getOrderPurchaseFromType(order_purchase));
            //进行保存
            ordersPurchaseService.save(order_purchase);

            //修改销售详单上的状态
            if (!StrUtil.isEmptyIfStr(orderItemSaleIds)) {

            }


            //不需要以货品进行区分了---因为上个接口已经按照货品进行聚合了-----一个货品对应一个供应商
            for (OrderItemPurchase item : list_supplierId_items) {
                List<OrderItemPurchase> list_item_details = item.getList_children();
                String pids = list_item_details.stream().map(item2 -> item2.getId() + "").distinct().collect(Collectors.joining(","));
                item.setPids(pids);
                //4.设置关联属性------上个接口已经赋值了---销售订单,销售详单,销售详单占用---ptIds,ptmIds
                //5.生产的关联属性----上个接口已经赋值了

                item.setOrderId(order_purchase.getId());
                item.setType(PurchaseType.order);//类型是-----采购订单
                orderItemPurchaseService.save(item);


                //更新申购申请单---详单上的状态---设置他的下级id
                boolean update = orderItemPurchaseService.lambdaUpdate()
                        .set(OrderItemPurchase::getChildrenPurchaseItemId, item.getId())
                        .inSql(OrderItemPurchase::getId, pids).update();


                //更新采购引擎中关联关系与价格
                if (syncGoodsPrice) { //需要同步引擎
                    boolean b = supplierGoodsService.updateZbSupplierGoods(item.getGoodsId(), supplierId, item.getPrice().toPlainString());
                }
            }
        }
        String hms = DateUtils.get_hms2();
        List<OrderItemPurchase> list_items_details = list_items.stream().flatMap(item -> item.getList_children().stream()).toList();
        List<Long> list_sg_order_ids = list_items_details.stream().map(OrderItemPurchase::getOrderId).distinct().toList();
        //更新采购申请单转成采购订单的时间
        ordersPurchaseService.lambdaUpdate()
                .set(OrdersPurchase::getConvertNextOrderTime, hms)
                .in(OrdersPurchase::getId, list_sg_order_ids).update();
        //更新销售详单中的采购状态---将销售订单上的详单取出来
        List<Long> list_orderItemSale_ids = list_items.stream()//list_items上的saleorderIds和saleitemIds--在上个接口已经做了聚合
                .filter(item -> !StrUtil.isEmptyIfStr(item.getOrderItemSaleIds()))
                //需要ptmIds和ptIds都为null才可以---排除由生产触发的采购
                .filter(item -> StrUtil.isEmptyIfStr(item.getPtmIds()) && StrUtil.isEmptyIfStr(item.getPtIds()))
                .flatMap(item -> Arrays.stream(item.getOrderItemSaleIds().split(",")))
                .map(Long::valueOf)
                .toList();
        if (!list_orderItemSale_ids.isEmpty()) {
            //需要判断--不能是由生产触发的采购才可以
            boolean update = orderItemSaleService.lambdaUpdate()
                    .set(OrderItemSale::getPurchaseState, OrderSaleState.PURCHASE_ING)
                    .in(OrderItemSale::getId, list_orderItemSale_ids)
                    .update();
        }

        return Result.success();
    }

    @GetMapping("/getWithItemsById")
    public Result getWithItemsById(long id) {
        OrdersPurchase order = ordersPurchaseService.getById(id);
        List<OrderItemPurchase> list_items = orderItemPurchaseService.lambdaQuery().eq(OrderItemPurchase::getOrderId, id).list();
        order.setList_items(list_items);
        return Result.success(order);
    }

    @GetMapping("/getWithItemsById2")
    public Result getWithItemsById2(long id) {
        OrdersPurchase order = ordersPurchaseService.getById(id);
        List<OrderItemPurchase> list_items = orderItemPurchaseService.lambdaQuery().eq(OrderItemPurchase::getOrderId, id).list();
        if (StrUtil.isEmptyIfStr(order.getYsTime())){
            for (OrderItemPurchase item : list_items) {
                item.setYsCount(item.getPurchaseCount());
                item.setYsPrice(item.getPrice());
                item.setYsSum(item.getSum());
            }
        }
        order.setYsSum(order.getSum());
        order.setList_items(list_items);
        return Result.success(order);
    }


    @GetMapping("/getItemsByOrderIds")
    public Result getItemsByOrderIds(String orderIds) {
        List<Integer> list_dept_ids = deptService.getDeptIdsByTypes(LansTools.getEnterPriseId(), DeptType.ProcessingCenter, DeptType.PSZX);
        //获取采购单
        List<OrderItemPurchase> list = orderItemPurchaseService.lambdaQuery()
                .inSql(OrderItemPurchase::getOrderId, orderIds)
                .eq(OrderItemPurchase::getType, PurchaseType.ys).list();
//                .eq(OrderItemPurchase::getType, PurchaseType.order).list();
        //2.进行合并---依据货品进行合并
        Map<Integer, List<OrderItemPurchase>> map_goodsId_list = list.stream().collect(Collectors.groupingBy(OrderItemPurchase::getGoodsId));
        ArrayList<OrderItemPurchase> list_result = new ArrayList<>();
        for (Map.Entry<Integer, List<OrderItemPurchase>> entry : map_goodsId_list.entrySet()) {
            Integer goodsId = entry.getKey();
            List<OrderItemPurchase> list_goods_purchase = entry.getValue();

            OrderItemPurchase item_purchase_first = list_goods_purchase.get(0);
            //考本一下
            OrderItemPurchase item_copy = new OrderItemPurchase();
            BeanUtils.copyProperties(item_purchase_first, item_copy, "id");


            List<Inventory> list_inventory = inventoryService.listByGoodsAndDeptIds(goodsId, list_dept_ids);
            if (!list_inventory.isEmpty()) {
                Inventory inventory = list_inventory.get(0);
                item_copy.setInventoryId(inventory.getId());
                item_copy.setInventoryName(inventory.getInventoryName());
            }
            BigDecimal total_count_purchase = new BigDecimal("0");
            BigDecimal total_count_purchase_ys = new BigDecimal("0");
            BigDecimal total_count_zy = new BigDecimal("0");
            BigDecimal total_count_require = new BigDecimal("0");

            //orderSaleIds , orderItemSaleIds
            ArrayList<String> list_orderSale_ids = new ArrayList<>();
            ArrayList<String> list_orderSale_item_ids = new ArrayList<>();
            ArrayList<String> list_orderSale_item_zy_ids = new ArrayList<>();
            ArrayList<String> list_md_order_item_ids = new ArrayList<>();

            ArrayList<String> list_ptIds = new ArrayList<>();
            ArrayList<String> list_ptmIds = new ArrayList<>();
            //ptmIds,ptIds
            for (OrderItemPurchase itemPurchase : list_goods_purchase) {
                total_count_purchase = total_count_purchase.add(itemPurchase.getPurchaseCount());
                total_count_purchase_ys = total_count_purchase_ys.add(itemPurchase.getYsCount());
                total_count_zy = total_count_zy.add(itemPurchase.getZyCount());
                total_count_require = total_count_require.add(itemPurchase.getRequireCount());
                if (!StrUtil.isEmptyIfStr(itemPurchase.getOrderSaleIds())) {
                    list_orderSale_ids.addAll(List.of(itemPurchase.getOrderSaleIds().split(",")));
                    list_orderSale_item_ids.addAll(List.of(itemPurchase.getOrderItemSaleIds().split(",")));
                }
                //只收集合法的详单id----避免历史脏值(如"null")继续透传给前端
                list_md_order_item_ids.addAll(LansTools.toLongIds(itemPurchase.getFromMdOrderItemIds()).stream().map(String::valueOf).toList());

                if (!StrUtil.isEmptyIfStr(itemPurchase.getOrderItemSaleIdsZy())) {
                    list_orderSale_item_zy_ids.addAll(List.of(itemPurchase.getOrderItemSaleIdsZy().split(",")));
                }
                if (!StrUtil.isEmptyIfStr(itemPurchase.getPtIds())) {
                    list_ptIds.addAll(List.of(itemPurchase.getPtIds().split(",")));
                }
                if (!StrUtil.isEmptyIfStr(itemPurchase.getPtmIds())) {
                    list_ptmIds.addAll(List.of(itemPurchase.getPtmIds().split(",")));
                }
            }
            //采购量
            item_copy.setPurchaseCount(total_count_purchase);
            item_copy.setYsCount(total_count_purchase_ys);
            //计算采购金额
            if (item_copy.getPrice() != null) {
                BigDecimal sum = item_copy.getPrice().multiply(total_count_purchase);
                BigDecimal sum_ys = item_copy.getPrice().multiply(total_count_purchase_ys);
                item_copy.setSum(sum);
                item_copy.setYsSum(sum_ys);
            }
            //占用量
            item_copy.setZyCount(total_count_zy);
            //关联id
            String orderSaleIds = list_orderSale_ids.stream().distinct().collect(Collectors.joining(","));
            String orderSaleItemIds = list_orderSale_item_ids.stream().distinct().collect(Collectors.joining(","));
            String orderSaleItemZyIds = list_orderSale_item_zy_ids.stream().distinct().collect(Collectors.joining(","));
            String ptIds = list_ptIds.stream().distinct().collect(Collectors.joining(","));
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
        return Result.success(list_result);
    }


    @GetMapping("listZbPurchaseGoodsByNameDim") //由goodsController中listSaleGoodsByNameDim改写
    public Result listZbPurchaseGoodsByNameDim(String goodsName) {
        List<Goods> list = goodsService.lambdaQuery().eq(Goods::getEnterpriseId, LansTools.getEnterPriseId())
                .like(Goods::getName, goodsName)
                .isNull(Goods::getPid)
                .like(Goods::getMaterialTypes, MaterialTypes.PURCHASE).list();

        List<Integer> list_deptIds = deptService.getDeptIdsByTypes(LansTools.getEnterPriseId(), DeptType.PSZX, DeptType.ProcessingCenter);

        list.forEach(goods -> {
            //计算skus
            if (goods.isSpuProduct()) {
                List<Goods> list_skus = goodsService.lambdaQuery().eq(Goods::getPid, goods.getId()).list();
                list_skus.forEach(sku -> {

//                    Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
//                    goods.setUnit_base(unit_base.getName());

                    if (goods.isMultiUnit()) {
                        List<GoodsUnit> list_units = goodsUnitService.queryListUnits(goods.getId());
                        GoodsUnit unit_base = list_units.stream().filter(item -> item.getType() == GoodsUnitType.BASE.getType()).findFirst().get();
                        goods.setUnit_base(unit_base.getBaseUnitName());
//                goods.setOrderUnitId(unit_base.getUnitId());//设置订货单位id
                        goods.setList_units(list_units);
                        goods.setRatio(unit_base.getRatio());

                    } else {
                        Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
                        goods.setUnit_base(unit_base.getName());
                        goods.setRatio(unit_base.getRatio());
//                goods.setOrderUnitId(unit_base.getId());
                    }


                    //获取价格
                    List<SupplierGoods> list_zb_suppliers = supplierGoodsService.listSuppliersByGoodsIdAndSupplierType(sku.getId(), SupplierType.ZB);
                    if (!list_zb_suppliers.isEmpty()) {
                        SupplierGoods supplierGoods = list_zb_suppliers.get(0);
                        sku.setPrice(supplierGoods.getGoodsPrice());
                    }
                });
                goods.setList_skus(list_skus);
            } else {
//                Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.ORDER.getType());
//                goods.setUnit_order(unit.getName());

//                Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
//                goods.setUnit_base(unit_base.getName());
                //多单位设置
                if (goods.isMultiUnit()) {
                    List<GoodsUnit> list_units = goodsUnitService.queryListUnits(goods.getId());
                    GoodsUnit unit_base = list_units.stream().filter(item -> item.getType() == GoodsUnitType.BASE.getType()).findFirst().get();
                    goods.setUnit_base(unit_base.getBaseUnitName());
//                goods.setOrderUnitId(unit_base.getUnitId());//设置订货单位id
                    goods.setList_units(list_units);
                    goods.setRatio(unit_base.getRatio());

                } else {
                    Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
                    goods.setUnit_base(unit_base.getName());
                    goods.setRatio(unit_base.getRatio());
//                goods.setOrderUnitId(unit_base.getId());
                }


                //获取价格
                //获取价格
                List<SupplierGoods> list_zb_suppliers = supplierGoodsService.listSuppliersByGoodsIdAndSupplierType(goods.getId(), SupplierType.ZB);
                if (!list_zb_suppliers.isEmpty()) {
                    SupplierGoods supplierGoods = list_zb_suppliers.get(0);
                    goods.setPrice(supplierGoods.getGoodsPrice());
                }
            }

        });


        return Result.success(list);
    }

    @PostMapping("/updatePs")
    public Result updatePs(@RequestBody OrdersPurchase ordersPurchase) {

        boolean update = ordersPurchaseService.update(new LambdaUpdateWrapper<OrdersPurchase>()
                .set(OrdersPurchase::getPs, ordersPurchase.getPs())
                .eq(OrdersPurchase::getId, ordersPurchase.getId()));
        return Result.success();
    }

    @GetMapping("/updateDeliveryType")
    @Transactional(rollbackFor = Exception.class)
    public Result updateDeliveryType(Long orderId, int deliveryType) {
        boolean update = ordersPurchaseService.update(new LambdaUpdateWrapper<OrdersPurchase>()
                .set(OrdersPurchase::getDeliveryType, deliveryType)
                .eq(OrdersPurchase::getId, orderId));
        //在此处也需要同步门店详单配送方式
        List<OrderItemPurchase> list_items = orderItemPurchaseService.lambdaQuery().eq(OrderItemPurchase::getOrderId, orderId).list();
        for (OrderItemPurchase item : list_items) {
            if (!StrUtil.isEmptyIfStr(item.getOrderItemSaleIds())) {
                List<Long> list_order_item_ids = LansTools.toLongIds(item.getFromMdOrderItemIds());
                for (Long orderItemId : list_order_item_ids) {
                    orderItemService.lambdaUpdate()
                            .set(OrderItem::getDeliveryType, deliveryType)
                            .eq(OrderItem::getId, orderItemId)
                            .update();

                    //如果是直送---这里是需要需要删除的
//                    if (deliveryType == DeliveryType.ZHISONG){
//                        orderItemPurchaseDetailService.lambdaUpdate()
//                                .eq(OrderItemPurchaseDetail::getOrderItemId, orderItemId)
//                                .remove();
//                }

                }
            }

        }


        return Result.success();
    }

    @RequestMapping("/exportExcelByOrderIds")
    public Result exportExcelByOrderIds(String orderIds) {
        if (StrUtil.isEmptyIfStr(orderIds)) {
            return Result.error("请选择订单");
        }
        int enterPriseId = LansTools.getEnterPriseId();
        //1.获取配送中心地址
        Dept dept_pszx = deptService.getPszxDept(enterPriseId);


        List<OrdersPurchase> list_orders = ordersPurchaseService.list(new LambdaQueryWrapper<OrdersPurchase>()
                .inSql(OrdersPurchase::getId, orderIds));

        //此处的前提是:一个供应商一个采购单---所以这里是同一个供应商的单据
        for (OrdersPurchase ordersPurchase : list_orders) {
            List<OrderItemPurchase> list_items = orderItemPurchaseService.list(new LambdaQueryWrapper<OrderItemPurchase>()
                    .eq(OrderItemPurchase::getOrderId, ordersPurchase.getId()));
            ordersPurchase.setList_items(list_items);
            //1.如果是直送---是一种数据格式
            if (ordersPurchase.getDeliveryType() == DeliveryType.ZHISONG) {
                ordersPurchase.setDeliveryAddress(dept_pszx.getAddress());
            } else if (ordersPurchase.getDeliveryType() == DeliveryType.DAISONG) {
                //2.代送的话,除了总的数量-----还需要依据门店区分-----依据货品(分拣单)区分
                //a.依据分拣单进行区分
                for (OrderItemPurchase orderItemPurchase : list_items) {
                    if (!StrUtil.isEmptyIfStr(orderItemPurchase.getOrderItemSaleIds())) {
                        //b.获取到对应的销售详单
                        List<OrderItemSale> list_item_sales = orderItemSaleService.list(new LambdaQueryWrapper<OrderItemSale>()
                                .inSql(OrderItemSale::getId, orderItemPurchase.getOrderItemSaleIds()));
                        orderItemPurchase.setList_item_sale(list_item_sales);
                        //c.获取销售详单---对应的门店的地址
                        for (OrderItemSale itemSale : list_item_sales) {
                            Dept dept_md = deptService.getById(itemSale.getMdId());
                            if (dept_md != null) {
                                itemSale.setMdName(dept_md.getDeptName());
                                itemSale.setDeliveryAddress(dept_md.getAddress());
                            }
                        }
                    }
                }
            }
        }
        return Result.success(list_orders);
    }


}




















