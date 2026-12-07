package com.lans.scm.controller.purchase;


import cn.hutool.core.lang.Pair;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.PurchaseType;
import com.lans.scm.service.*;
import com.lans.scm.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/orderPurchaseRk")
public class OrderPurchaseRukuController {
    @Autowired
    OrdersPurchaseService ordersPurchaseService;
    @Autowired
    OrderItemPurchaseService orderItemPurchaseService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    DeptService deptService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    InventoryFlowService inventoryFlowService;
    @Autowired
    private OrderItemSaleService orderItemSaleService;
    @Autowired
    InventoryZyService inventoryZyService;

    @GetMapping("/list")
    public Result list(int currentPage, int pageSize, LocalDate startDate, LocalDate endDate) {
        LocalDate endDate2 = endDate.plusDays(1);//手动增加一天---因为createtime是datetime格式
        LambdaQueryWrapper<OrdersPurchase> wrapper = new LambdaQueryWrapper<OrdersPurchase>().eq(OrdersPurchase::getEnterpriseId, LansTools.getEnterPriseId())
                .between(OrdersPurchase::getCreateTime, startDate, endDate2)
                .eq(OrdersPurchase::getType, PurchaseType.rk)
                .orderByDesc(OrdersPurchase::getCreateTime);//获取采购入库单
        Page<OrdersPurchase> page = ordersPurchaseService.page(new Page<>(currentPage, pageSize), wrapper);
        page.getRecords().forEach(order ->{
            String fromOrderCodes = ordersPurchaseService.getFromOrderCodes(order);
            order.setFromCodes(fromOrderCodes);
        });
        return Result.success(page);
    }

    @GetMapping("/listPurchaseOrder")
    public Result listPurchaseOrder(@RequestParam(value = "startDate", required = false) LocalDate startDate, @RequestParam(value = "endDate", required = false) LocalDate endDate) {

        LambdaQueryWrapper<OrdersPurchase> queryWrapper = new LambdaQueryWrapper<OrdersPurchase>()
                .eq(OrdersPurchase::getEnterpriseId, LansTools.getEnterPriseId())
//                .eq(OrdersPurchase::getType, PurchaseType.order)//采购订单中查找
                .eq(OrdersPurchase::getType, PurchaseType.ys)//采购订单中查找
                .isNull(OrdersPurchase::getConvertNextOrderTime);
//                .eq(OrdersPurchase::isAllToRuku, false);//没有全部完成供应商的匹配才可以
        if (startDate != null && endDate != null) {
            LocalDate endDate2 = endDate.plusDays(1);
            queryWrapper.between(OrdersPurchase::getCreateTime, startDate, endDate2);
        }

        List<OrdersPurchase> list = ordersPurchaseService.list(queryWrapper);

        //获取配送中心
//        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);

        //获取加工中心
//        Dept dept_jgzx = deptService.getByType(DeptType.ProcessingCenter, LansTools.getEnterPriseId()).get(0);

        List<Integer> list_dept_ids = deptService.getDeptIdsByTypes(LansTools.getEnterPriseId(), DeptType.PSZX, DeptType.ProcessingCenter);

        for (OrdersPurchase order : list) {
            List<OrderItemPurchase> list_items = orderItemPurchaseService.lambdaQuery().eq(OrderItemPurchase::getOrderId, order.getId()).list();
            for (OrderItemPurchase item_purchase : list_items) {
                //1.计算所属仓库---计算的是仓库属性
                List<Supplier> list_zb_suppliers = supplierService.listZbSupplierByGoodsId(item_purchase.getGoodsId());
                //获取配送中心的仓库--因为是采购--所以入库配送中心
//                List<Inventory> list_inventory = inventoryService.listByDeptIdAndGoodsId(dept_pszx.getId(), item_purchase.getGoodsId());
//                List<Inventory> list_inventory = inventoryService.listByDeptIdAndGoodsId(dept_jgzx.getId(), item_purchase.getGoodsId());
                List<Inventory> list_inventory = inventoryService.listByGoodsAndDeptIds(item_purchase.getGoodsId(), list_dept_ids);
                if (!list_inventory.isEmpty()) {
                    Inventory inventory = list_inventory.get(0);
                    item_purchase.setInventoryId(inventory.getId());
                    item_purchase.setInventoryName(inventory.getInventoryName());
                }
            }
            order.setList_items(list_items);
        }
        return Result.success(list);
    }

    @PostMapping("/generatePurchaseRukuOrder")
    @Transactional(rollbackFor = Exception.class)
    public Result generatePurchaseRukuOrder(@RequestBody List<OrderItemPurchase> list_items) {
        int enterPriseId = LansTools.getEnterPriseId();

        //按照供应商进行区分----------
        //1.依据供应商id进行区分
        List<Integer> list_dept_ids = deptService.getDeptIdsByTypes(enterPriseId, DeptType.PSZX, DeptType.ProcessingCenter);
        Map<Integer, List<OrderItemPurchase>> map_supplier_list = list_items.stream().collect(Collectors.groupingBy(OrderItemPurchase::getSupplierId));
        for (Map.Entry<Integer, List<OrderItemPurchase>> entr : map_supplier_list.entrySet()) {
            Integer supplierId = entr.getKey();
            List<OrderItemPurchase> list_supplierId_items = entr.getValue();


            //1.构建采购入库单
            OrdersPurchase order_purchase_ruku = new OrdersPurchase();//采购入库
            order_purchase_ruku.setCode("CGRK" + DateUtils.get_hms() + supplierId);
            order_purchase_ruku.setType(PurchaseType.rk);//类型是-----采购入库订单

            //1.计算金额
//            BigDecimal sum = list_supplierId_items.stream().map(OrderItemPurchase::getSum).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal sum = list_supplierId_items.stream().map(OrderItemPurchase::getYsSum).reduce(BigDecimal.ZERO, BigDecimal::add);
            order_purchase_ruku.setSum(sum);
            //2.计算种类
            long count_goods = list_supplierId_items.stream().map(OrderItemPurchase::getGoodsId).distinct().count();
            order_purchase_ruku.setCount((int) count_goods);
            order_purchase_ruku.setEnterpriseId(enterPriseId);
            //3.pids计算---采购入库单的上级是采购订单
            List<OrderItemPurchase> list_detail_purchase_items = list_supplierId_items.stream().flatMap(item -> item.getList_children().stream()).toList();
            List<Long> list_sg_orderIds = list_detail_purchase_items.stream().map(OrderItemPurchase::getOrderId).distinct().toList();
            order_purchase_ruku.setPids(StrUtil.join(",", list_sg_orderIds));
            //4.设置关联属性
            //a.销售的关联属性
            Pair<String, String> pairSaleRelaitonIds = orderItemPurchaseService.getPairSaleRelaitonIds(list_supplierId_items);
            String orderSaleIds = pairSaleRelaitonIds.getKey();
            String orderItemSaleIds = pairSaleRelaitonIds.getValue();
            order_purchase_ruku.setOrderSaleIds(orderSaleIds);
            order_purchase_ruku.setOrderItemSaleIds(orderItemSaleIds);
            //b.生产的关联属性
            Pair<String, String> pairPtmPtIds = orderItemPurchaseService.getPairPtPtmIds(list_supplierId_items);
            String ptmIds = pairPtmPtIds.getKey();
            String ptIds = pairPtmPtIds.getValue();
            order_purchase_ruku.setPtmIds(ptmIds);
            order_purchase_ruku.setPtIds(ptIds);

            order_purchase_ruku.setFromType(OrderStateUtils.getOrderPurchaseFromType(order_purchase_ruku));


            //设置供应商信息
            order_purchase_ruku.setSupplierId(supplierId);
            order_purchase_ruku.setSupplierName(list_supplierId_items.get(0).getSupplierName());
            //进行保存
            ordersPurchaseService.save(order_purchase_ruku);



            //不需要以货品进行区分了---因为上个接口已经按照货品进行聚合了-----一个货品对应一个供应商
            for (OrderItemPurchase item : list_supplierId_items) {
                List<OrderItemPurchase> list_item_details = item.getList_children();
                String pids = list_item_details.stream().map(item2 -> item2.getId() + "").distinct().collect(Collectors.joining(","));
                item.setPids(pids);
                item.setRelationId(null);//pid只是验收单使用
                //采购量,占用量等--上个接口已经有了---仓库也有了
                //设置关联属性------上个接口已经赋值了
                //生产的关联属性----上个接口已经赋值了


                item.setOrderId(order_purchase_ruku.getId());
                item.setType(PurchaseType.rk);
                item.setEnterpriseId(enterPriseId); //其实已经拷贝过去了
                orderItemPurchaseService.save(item);


                //1.查找本地local的库存---仓库变动
                List<InventoryItems> list_inventory_items_local = inventoryItemsService.getByGoodsAndDeptIds(item.getGoodsId(), list_dept_ids);
                Inventory inventory = inventoryService.getById(item.getInventoryId());
                if (!list_inventory_items_local.isEmpty()) {
                    InventoryItems inventory_local = list_inventory_items_local.get(0);

                    //3.价格,数量--重新计算
//                    Pair<BigDecimal, BigDecimal> bg_cout_cost = inventoryItemsService.updateAddCostPrice(inventory_local, item.getPurchaseCount().toPlainString(), item.getPrice().toPlainString());
                    Pair<BigDecimal, BigDecimal> bg_cout_cost = inventoryItemsService.updateAddCostPrice(inventory_local, item.getYsCount().toPlainString(), item.getPrice().toPlainString());
                    BigDecimal remain_count = bg_cout_cost.getKey();
                    BigDecimal cost_price = bg_cout_cost.getValue();

                    boolean update_inventory_items = inventoryItemsService.lambdaUpdate()
                            .set(InventoryItems::getDeptId, inventory.getDeptId())
                            .set(InventoryItems::getInventoryId, inventory.getId())
                            .set(InventoryItems::getCount, remain_count.toPlainString())//更新数量
                            .set(InventoryItems::getCostPrice, cost_price.toPlainString())//更新价格
                            .eq(InventoryItems::getId, inventory_local.getId()).update();
                    //增加流水
                    inventoryFlowService.saveByPurchaseItem(order_purchase_ruku,item, inventory_local);
                }else{//本地就没有----进行新建
                    InventoryItems inventory_items = new InventoryItems();
                    inventory_items.setGoodsId(Long.valueOf(item.getGoodsId()));
                    inventory_items.setInventoryId(inventory.getId());
                    inventory_items.setDeptId(inventory.getDeptId());
                    inventory_items.setEnterpriseId(enterPriseId);
                    inventory_items.setCostPrice(item.getPrice().toPlainString());
//                    inventory_items.setCount(item.getPurchaseCount().toPlainString()); //设置数量
                    inventory_items.setCount(item.getYsCount().toPlainString()); //设置数量
                    //进行保存
                    inventoryItemsService.save(inventory_items);

                    //增加流水--本地没有增加流水--那么count是0的
                    inventory_items.setCount("0");
                    inventoryFlowService.saveByPurchaseItem(order_purchase_ruku,item, inventory_items);
                }
                //更新采购订单上的关联--------设置采购订单详单上的下级入库详单id
                boolean update = orderItemPurchaseService.lambdaUpdate()
                        .set(OrderItemPurchase::getChildrenRukuItemId, item.getId())
                        .inSql(OrderItemPurchase::getId, pids).update();

            }
        }
        //1.更新采购订单下的详单
        String hms = DateUtils.get_hms2();
        List<OrderItemPurchase> list_items_details = list_items.stream().flatMap(item -> item.getList_children().stream()).toList();
        List<Long> list_cg_order_ids = list_items_details.stream().map(OrderItemPurchase::getOrderId).distinct().toList();
        //更新采购订单转成采购订单的时间
        ordersPurchaseService.lambdaUpdate()
                .set(OrdersPurchase::getConvertNextOrderTime, hms)
                .in(OrdersPurchase::getId, list_cg_order_ids).update();
        //2.更新---销售详单中的状态---需要将由生产触发的采购---去掉
        List<Long> list_orderItemSale_ids = list_items.stream() //list_items上的saleorderIds和saleitemIds--在上个接口已经做了聚合
                .filter(item -> !StrUtil.isEmptyIfStr(item.getOrderItemSaleIds()))
                //需要ptmIds和ptIds都为null才可以---排除由生产触发的采购
                .filter(item -> StrUtil.isEmptyIfStr(item.getPtmIds()) && StrUtil.isEmptyIfStr(item.getPtIds()))
                .flatMap(item -> Arrays.stream(item.getOrderItemSaleIds().split(",")))
                .map(Long::valueOf)
                .toList();
        if (!list_orderItemSale_ids.isEmpty()){
            //需要判断--不能是由生产触发的采购才可以
            boolean update = orderItemSaleService.lambdaUpdate().set(OrderItemSale::getPurchaseState, OrderSaleState.PURCHASE_ALL_IN_STORE)
                    .in(OrderItemSale::getId, list_orderItemSale_ids)
                    .update();
        }

        //3.生成库存占用量
        List<OrderItemPurchase> list_items_zy = list_items.stream().filter(item -> item.getZyCount().compareTo(BigDecimal.ZERO) > 0).toList();
        for (OrderItemPurchase item_purchase_zy : list_items_zy) {
            InventoryZy item = new InventoryZy();
            item.setGoodsId(item_purchase_zy.getGoodsId());
            item.setCount(item_purchase_zy.getZyCount());
            item.setEnterpriseId(enterPriseId);
            item.setSaleItemIds(item_purchase_zy.getOrderItemSaleIdsZy());//上个接口已经赋值
            item.setPtIds(item_purchase_zy.getPtIds());//上个接口已赋值-----领料时候使用
            item.setPtmIds(item_purchase_zy.getPtmIds());//上个接口已赋值---领料时候使用
            //然后进行保存
            inventoryZyService.save(item);


            //更新销售详单或者生产单中的zyId
            if (!StrUtil.isEmptyIfStr(item_purchase_zy.getOrderItemSaleIdsZy())){
             List<OrderItemSale> list_item_sale = orderItemSaleService.lambdaQuery().inSql(OrderItemSale::getId,
                     item_purchase_zy.getOrderItemSaleIdsZy()).list();
                //更新销售详单中占用关系
                for (OrderItemSale item_sle_detail : list_item_sale) {
                    String zyIds_local = item_sle_detail.getInventoryZyIds();
                    if (!StrUtil.isEmptyIfStr(zyIds_local)){
                        zyIds_local = zyIds_local+","+item.getId();
                    }else{
                        zyIds_local = item.getId()+"";
                    }
                    boolean update = orderItemSaleService.lambdaUpdate().set(OrderItemSale::getInventoryZyIds, zyIds_local)
                            .eq(OrderItemSale::getId, item_sle_detail.getId()).update();
                }
            }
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
}




















