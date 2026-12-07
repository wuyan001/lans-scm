package com.lans.scm.controller.psview.md;


import cn.hutool.core.util.StrUtil;
import com.lans.scm.bean.*;
import com.lans.scm.common.*;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderStateUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RequestMapping("/psmd/mrp")
@RestController
public class PsMdMrpController {

    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    InventoryZyService inventoryZyService;
    @Autowired
    DeptService deptService;
    @Autowired
    PretaskService pretaskService;
    @Autowired
    BomService bomService;
    @Autowired
    PretaskbomItemService pretaskbomItemService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    OrdersPurchaseService  ordersPurchaseService;
    @Autowired
    OrderItemPurchaseService orderItemPurchaseService;
    @Autowired
    SalemrpService salemrpService;
    @Autowired
    SaleMrpItemService saleMrpItemService;

//
//
//    @GetMapping("/getMrpBySaleOutItems")
//    public Result getMrpByOrderItems(String orderIds) {
//        //1.获取详单
//        List<OrderItem> list_items = orderItemService.lambdaQuery().inSql(OrderItem::getOrderId, orderIds).list();
//        List<Integer> list_deptIds = deptService.getDeptIdsByTypes(LansTools.getEnterPriseId(), DeptType.PSZX, DeptType.ProcessingCenter);
//
//        ArrayList<OrderItem> list_result = new ArrayList<>();
//        //进行合并重组
//        Map<Integer, List<OrderItem>> map_goodsId_list_items = list_items.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));
//        for (Map.Entry<Integer, List<OrderItem>> entry : map_goodsId_list_items.entrySet()) {
//            Integer goodsId = entry.getKey();
//            List<OrderItem> list_goodsId_items = entry.getValue();
//            OrderItem ite_first = list_goodsId_items.get(0);
//
//
//            //拷贝一下
//            OrderItem item_copy = new OrderItem();
//            BeanUtils.copyProperties(ite_first, item_copy, "id");
//
//            //1.总的任务量
//            BigDecimal count_total_task = list_goodsId_items.stream()
//                    .map(item ->{
//                        String orderCount = item.getOrderCount();
//                        return orderCount != null ? new BigDecimal(orderCount) : BigDecimal.ZERO;
//                    })
//                    .reduce(BigDecimal::add)
//                    .orElse(BigDecimal.ZERO);
//            item_copy.setOrderCount(count_total_task.setScale(2, RoundingMode.HALF_UP).toPlainString());
//
//            //3.库存可用量
//            BigDecimal inventoryCount = BigDecimal.ZERO;
//            List<InventoryItems> list_inventory_items = inventoryItemsService.getByGoodsAndDeptIds(goodsId, list_deptIds);
//            if (!list_inventory_items.isEmpty()) {
//                InventoryItems inventory_item = list_inventory_items.get(0);
//                Inventory inventory = inventoryService.getById(inventory_item.getInventoryId());
//                item_copy.setInventoryId(inventory.getId());
//                item_copy.setInventoryName(inventory.getInventoryName());
//                inventoryCount = new BigDecimal(inventory_item.getCount());
//            }
//            //设置库存量
//            item_copy.setInventoryCount(inventoryCount);
//            //b.库存占用量
//            BigDecimal inventoryZyCount = inventoryZyService.getZyCount(goodsId);
//            item_copy.setInventoryZyCount(inventoryZyCount);
//            //c.库存可用量
//            BigDecimal count_inventory_available = inventoryCount.subtract(inventoryZyCount);
//            item_copy.setInventoryAvailableCount(count_inventory_available);
//            //4.动态计算生产量与采购量---要出的话,只出一次--一次必须都出去----没有未出库量
//            //建议采购量   建议生产量
//            BigDecimal count_suggest = count_total_task.subtract(count_inventory_available);
//
//            //领用量----给详单设置
//            BigDecimal count_inventory_available_temp = count_inventory_available;
//            for (OrderItem item_detail : list_goodsId_items) {
//                BigDecimal count_suggest_ly = BigDecimal.ZERO;
//                if (count_inventory_available_temp.compareTo(BigDecimal.ZERO) > 0) { //库存有可用量
//                    BigDecimal orderCount = new BigDecimal(item_detail.getOrderCount());
//                    if (count_inventory_available_temp.compareTo(orderCount) >= 0){//可用量够了
//                        count_suggest_ly = orderCount;
//                        count_inventory_available_temp = count_inventory_available_temp.subtract(orderCount);
//                    }else{//库存不够
//                        count_suggest_ly = count_inventory_available_temp;
//                        count_inventory_available_temp = BigDecimal.ZERO;
//                    }
//                }
//                item_detail.setLyCount(count_suggest_ly);
//                //绑定门店名称
//                Dept dept_name = deptService.getById(item_detail.getMdId());
//                item_detail.setMdName(dept_name.getDeptName());
//            }
//            //总的领用量
//            BigDecimal count_total_ly = list_goodsId_items.stream().map(OrderItem::getLyCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
//            item_copy.setLyCount(count_total_ly);
//
//            //计算总的生产量,总的领用量
//            BigDecimal total_count_process_purchase = count_total_task.subtract(count_total_ly);
//
//            if (item_copy.getMaterialTypes().contains(MaterialTypes.PURCHASE + "")) {
//                //总的计划采购量 = 总的需求量 - 总的领用量
//                item_copy.setSuggestPurchaseCount(total_count_process_purchase);
//            } else if (item_copy.getMaterialTypes().contains(MaterialTypes.PROCESSSELF + "") || item_copy.getMaterialTypes().contains(MaterialTypes.PROCESSOUT + "")) {
//                //总的计划采购量 = 总的需求量 - 总的领用量
//                item_copy.setSuggestProcessCount(total_count_process_purchase);
//            }
//
//            item_copy.setList_children(list_goodsId_items);
//            list_result.add(item_copy);
//
//        }
//        return Result.success(list_result);
//    }
//
//
//    @PostMapping("/generateMrpOrder")
//    @Transactional(rollbackFor = Exception.class)
//    public Result generateMrpOrder(@RequestBody List<OrderItem> list_items, @RequestParam("projectName") String projectName) {
//        //1.将采购的和生产的分别处理
//        List<OrderItem> list_process = list_items.stream().
//                filter(item -> item.getMaterialTypes()
//                        .contains(MaterialTypes.PROCESSSELF + "") || item.getMaterialTypes().contains(MaterialTypes.PROCESSOUT + ""))
//                .filter(item -> item.getSuggestProcessCount().compareTo(BigDecimal.ZERO) > 0)
//                .toList();
//        List<OrderItem> list_purchase = list_items.stream()
//                .filter(item -> item.getMaterialTypes().contains(MaterialTypes.PURCHASE + ""))
//                .filter(item -> item.getSuggestPurchaseCount().compareTo(BigDecimal.ZERO) > 0)
//                .toList();
//        //需要处理占用情况
//        List<OrderItem> list_ly_items = list_items.stream().filter(item -> item.getLyCount().compareTo(BigDecimal.ZERO) > 0).toList();
//
//
//        ArrayList<Pretask> list_pretask = generateProcessOrder(list_process, projectName);
//        OrdersPurchase purchaseOrder = generatePurchaseOrder(list_purchase, projectName);
//        generateZyItems(list_ly_items);
//
//        //saleMrp结果集
//        List<OrderItem> list_all_detail_items = list_items.stream().flatMap(item -> item.getList_children().stream()).toList();
//        String orderYhIds = list_all_detail_items.stream().map(item -> item.getOrderId() + "").distinct().collect(Collectors.joining(","));
//        //1.构建mrp结果集
//        int enterPriseId = LansTools.getEnterPriseId();
//        Salemrp mrp = new Salemrp();
//        String code = "MRP" + DateUtils.get_hms();
//        mrp.setName(projectName);
//        mrp.setCode(code);
//        mrp.setYhOrderCount(orderYhIds.split(",").length);
//        mrp.setYhOrderIds(orderYhIds);
//        mrp.setEnterpriseId(enterPriseId);
//        String ptIds = list_pretask.stream().map(item -> item.getId() + "").collect(Collectors.joining(","));
//        mrp.setPtIds(ptIds);
//        mrp.setSgId(purchaseOrder.getId());
//        salemrpService.save(mrp);
//        //2.构建mrp详情
//        for (OrderItem itemYh : list_items) {
//            SaleMrpItem item = new SaleMrpItem();
//            List<OrderItem> list_details = itemYh.getList_children();
//            String yhItemIds = list_details.stream().map(item2 -> item2.getId() + "").distinct().collect(Collectors.joining(","));
//            item.setYhItemIds(yhItemIds);
//            item.setLyCount(itemYh.getLyCount());
//            item.setPurchaseCount(itemYh.getSuggestPurchaseCount());
//            item.setProcessCount(itemYh.getSuggestProcessCount());
//            item.setGoodsId(itemYh.getGoodsId());
//            item.setInventoryAvailableCount(itemYh.getInventoryAvailableCount());
//            item.setRequireCount(new BigDecimal(itemYh.getOrderCount()));
//            item.setOutInvCount(BigDecimal.ZERO);//总的出库量--默认0
//            item.setOrderId(mrp.getId());
//            saleMrpItemService.save(item);
//        }
//
//
//        //设置这些订单--执行了mrp运算
//        boolean update = orderService.lambdaUpdate()
//                .set(Order::getMrpId, mrp.getId())
//                .set(Order::getMrpCode, mrp.getCode())
//                .inSql(Order::getId, orderYhIds)
//                .update();
//
//        //将销售的摘取出来----生成销售单-----那他的出库就应当走销售出库单了
//        //采购入库-----生产入库----占用量转换------需要重新构思
//        //配送到哪里----在哪里进行设置
//        //结算关系的关联
//        //仓配,外采------是需要去掉的-----日询价需要处理的
//
//
//        return Result.success();
//    }
//
//    @GetMapping("/getMrpById")
//    public Result getMrpById(Long mrpId) {
//        ArrayList<OrderItem> list_result = new ArrayList<>();
//        Salemrp mrp = salemrpService.getById(mrpId);
//        //查找他对应的销售单
//        List<OrderItem> list_items = orderItemService.lambdaQuery().inSql(OrderItem::getOrderId, mrp.getYhOrderIds()).list();
//        //进行合并重组
//        Map<Integer, List<OrderItem>> map_goodsId_list_items = list_items.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));
//        for (Map.Entry<Integer, List<OrderItem>> entry : map_goodsId_list_items.entrySet()) {
//            List<OrderItem> list_goods_items = entry.getValue();
//            OrderItem itemSale_first2 = entry.getValue().get(0);
//
//            //拷贝一下
//            OrderItem itemYh_copy = new OrderItem();
//            BeanUtils.copyProperties(itemSale_first2, itemYh_copy);
//
//
//
//            //在mrp中查找对应的销售详单
//            List<SaleMrpItem> list_mrp_items = saleMrpItemService.lambdaQuery().eq(SaleMrpItem::getGoodsId, itemYh_copy.getGoodsId())
//                    .apply("find_in_set({0},yhItemIds) > 0", itemYh_copy.getId()).list();
//            if (!list_mrp_items.isEmpty()){
//                SaleMrpItem item_mrp = list_mrp_items.get(0);
//                itemYh_copy.setInventoryAvailableCount(item_mrp.getInventoryAvailableCount());
////                itemYh_copy.setNoOutCount(item_mrp.getRequireCount());
////                itemYh_copy.setOutInvTotalCount(item_mrp.getOutInvCount());
//
//                //需求量--就是订单量
//                itemYh_copy.setOrderCount(item_mrp.getRequireCount().toPlainString());
//
//
//                itemYh_copy.setSuggestProcessCount(item_mrp.getProcessCount());
//                itemYh_copy.setSuggestPurchaseCount(item_mrp.getPurchaseCount());
//                itemYh_copy.setLyCount(item_mrp.getLyCount());
//                itemYh_copy.setList_children(list_goods_items);
//
//
//
//                list_result.add(itemYh_copy);
//            }
//        }
//        mrp.setList_yh_items(list_result);
//        return Result.success(mrp);
//    }
//
//
//
//
//    @Transactional(rollbackFor = Exception.class)
//    public void generateZyItems(List<OrderItem> list_zy_items) {
//        //采购的占用-----在入库时候依据requireCount转换占用
//        int enterPriseId = LansTools.getEnterPriseId();
//        for (OrderItem item_yh_zy : list_zy_items) {
//            InventoryZy item = new InventoryZy();
//            item.setGoodsId(item_yh_zy.getGoodsId());
//            item.setCount(item_yh_zy.getLyCount());
//            item.setEnterpriseId(enterPriseId);
//
//            List<OrderItem> list_detail_item_yhs = item_yh_zy.getList_children();
//            String yhItemIds = list_detail_item_yhs.stream().map(item2 -> item2.getId() + "").collect(Collectors.joining(","));
//            item.setYhItemIds(yhItemIds);
//            //然后进行保存
//            inventoryZyService.save(item);
//            //更新销售详单中占用关系
//            for (OrderItem item_sle_detail : list_detail_item_yhs) {
//                String zyIds_local = item_sle_detail.getInventoryZyIds();
//                if (!StrUtil.isEmptyIfStr(zyIds_local)){
//                    zyIds_local = zyIds_local+","+item.getId();
//                }else{
//                    zyIds_local = item.getId()+"";
//                }
//                boolean update = orderItemService.lambdaUpdate().set(OrderItem::getInventoryZyIds, zyIds_local)
//                        .eq(OrderItem::getId, item_sle_detail.getId()).update();
//            }
//
//        }
//
//
//    }
//
//
//    @Transactional(rollbackFor = Exception.class)
//    public OrdersPurchase generatePurchaseOrder(List<OrderItem> list_purchase_items, String projectName) {
//        if (list_purchase_items.isEmpty()){
//            return  new OrdersPurchase();
//        }
//        int enterPriseId = LansTools.getEnterPriseId();
//
//        OrdersPurchase ordersPurchase = new OrdersPurchase();
//        String code = "YHSQS" + DateUtils.get_hms();//生成采购申请单
//        ordersPurchase.setCode(code);
//        long purchase_count = list_purchase_items.stream().map(OrderItem::getGoodsId).distinct().count();
//
//
//        ordersPurchase.setCount((int) purchase_count);
//        ordersPurchase.setEnterpriseId(enterPriseId);
//        ordersPurchase.setType(PurchaseType.request);
//
//
//        //3.获取销售单ids
//        List<OrderItem> list_all_detail_items = list_purchase_items.stream().flatMap(item -> item.getList_children().stream()).toList();
//        String orderYhIds = list_all_detail_items.stream().map(item -> item.getOrderId() + "").distinct().collect(Collectors.joining(","));
//        String orderItemYhIds = list_all_detail_items.stream().map(item -> item.getId() + "").distinct().collect(Collectors.joining(","));
//        //设置关联关系
//        ordersPurchase.setOrderYhIds(orderYhIds);
//        ordersPurchase.setOrderItemYhIds(orderItemYhIds);
//
//        ordersPurchase.setFromType(OrderStateUtils.getOrderPurchaseFromType(ordersPurchase));
//
//        ordersPurchaseService.save(ordersPurchase);
//
//        //每个item都是单独的一个货品------上一个接口中已经做了聚合
//        for (OrderItem orderItem : list_purchase_items) {
//            OrderItemPurchase orderItemPurchase = new OrderItemPurchase();
//            orderItemPurchase.setGoodsId(orderItem.getGoodsId());
//            orderItemPurchase.setGoodsName(orderItem.getGoodsName());
//            orderItemPurchase.setUnit(orderItem.getUnit());
//            orderItemPurchase.setSpec(orderItem.getGoodsSpec());
//            orderItemPurchase.setEnterpriseId(enterPriseId);
//            orderItemPurchase.setMaterialTypes(orderItem.getMaterialTypes());
//            orderItemPurchase.setOrderId(ordersPurchase.getId());//关联id
//
//            orderItemPurchase.setType(PurchaseType.request);
//
//            orderItemPurchase.setPurchaseCount(orderItem.getSuggestPurchaseCount());//采购量
//            //计算占用量 = 需求量 - 领用量
//            BigDecimal count_zy = new BigDecimal(orderItem.getOrderCount()).subtract(orderItem.getLyCount());
//            orderItemPurchase.setZyCount(count_zy);
//
//
//            //设置关联关系
//            List<OrderItem> list_detail_item_yhs = orderItem.getList_children();
//            String item_yh_ids = list_detail_item_yhs.stream().map(item -> "" + item.getId()).distinct().collect(Collectors.joining(","));
//            //设置orderSale的id
//            String order_yh_ids = list_detail_item_yhs.stream().map(item -> "" + item.getOrderId()).distinct().collect(Collectors.joining(","));
//            orderItemPurchase.setOrderYhIds(order_yh_ids);
//            orderItemPurchase.setOrderItemYhIds(item_yh_ids);
//
//
//            //计算采购中是否有占用量   =    需求量 > 领用量-------那么触发的采购就有占用的
//            List<OrderItem> list_detail_item_yh_zy = list_detail_item_yhs.stream().filter(item -> new BigDecimal(item.getOrderCount()).compareTo(item.getLyCount()) > 0).toList();
//            if (!list_detail_item_yh_zy.isEmpty()) {
//                String item_yh_zy_ids = list_detail_item_yh_zy.stream().map(item -> item.getId() + "").collect(Collectors.joining(","));
//                orderItemPurchase.setOrderItemYhIdsZy(item_yh_zy_ids);
//            }
//
//
//            orderItemPurchaseService.save(orderItemPurchase);
//
//
//
//
//            //2.销售订单状态更新---更新为完成中---不再是未启动----通过mrp运算来标识
////            boolean update1 = ordersSaleService.lambdaUpdate().set(OrdersSale::getExecuteState, OrderExecuteState.executing)
////                    .inSql(OrdersSale::getId, orderSaleIds).update();
//
//
//
//            for (OrderItem item : list_detail_item_yhs) {
//                //需要回写领用字段
//                boolean update = orderItemService.lambdaUpdate()
//                        .set(OrderItem::getPurchaseItemId, orderItemPurchase.getId())
//                        .set(OrderItem::getLyCount, item.getLyCount())
////                        .set(OrderItemSale::getMrpRequireCount, item.getNoOutCount())
//                        .eq(OrderItem::getId, item.getId()).update();
//            }
//        }
//        return ordersPurchase;
//    }
//
//    @Transactional(rollbackFor = Exception.class)
//    public ArrayList<Pretask> generateProcessOrder(List<OrderItem> list_process_items, String projectName) {
//
//
//        int enterPriseId = LansTools.getEnterPriseId();
//        ArrayList<Pretask> list = new ArrayList<>();
//        String hms = DateUtils.get_hms();
//        //每个item都是单独的一个货品------上一个接口中已经做了聚合
//        for (OrderItem orderItem : list_process_items) {
//            Pretask pretask = new Pretask();
//            String code = "PTYH" + hms + orderItem.getGoodsId();//因为货品已经做了聚合--所以code是不会重复的
//            pretask.setCode(code);
//            pretask.setMaterialTypes(orderItem.getMaterialTypes());
//            pretask.setSn(orderItem.isSn());
//            pretask.setGoodsId(Long.valueOf(orderItem.getGoodsId()));
//            pretask.setGoodsName(orderItem.getGoodsName());
//            pretask.setSpec(orderItem.getGoodsSpec());
//            pretask.setUnit(orderItem.getUnit());
//            pretask.setEnterpriseId(enterPriseId);
//            pretask.setName(projectName);//项目名称
//            pretask.setCount(orderItem.getSuggestProcessCount());//设置生产量
//            pretask.setLyCount(orderItem.getLyCount());//有一个领用量了---只是一个标记
//
//            //占用量 = 需求量 - 领用量
//            BigDecimal count_zy = new BigDecimal(orderItem.getOrderCount()).subtract(orderItem.getLyCount());
//            pretask.setZyCount(count_zy);
//            List<OrderItem> list_detail_order_items = orderItem.getList_children();
//
//
//            String item_yh_ids = list_detail_order_items.stream().map(item -> "" + item.getId()).distinct().collect(Collectors.joining(","));
//            pretask.setOrderItemYhIds(item_yh_ids);
//            //设置orderSale的id
//            String order_yh_ids = list_detail_order_items.stream().map(item -> "" + item.getOrderId()).distinct().collect(Collectors.joining(","));
//            pretask.setOrderYhIds(order_yh_ids);
//            pretaskService.save(pretask);
//
//            //2.销售订单状态更新---更新为完成中---不再是未启动----通过mrp运算来标识
////            boolean update1 = ordersSaleService.lambdaUpdate().set(OrdersSale::getExecuteState, OrderExecuteState.executing)
////                    .inSql(OrdersSale::getId, order_sale_ids).update();
//
////            //3.修改销售详单---销售详单--关联 Pretask
//
//            for (OrderItem item : list_detail_order_items) {
//                //需要回写领用字段
//                boolean update = orderItemService.lambdaUpdate()
//                        .set(OrderItem::getPtId, pretask.getId())
//                        .set(OrderItem::getLyCount, item.getLyCount())
//                        .eq(OrderItem::getId, item.getId()).update();
//            }
//            //todo 后续可以考虑将此步骤放到独立任务---确定bom时候执行
//            List<BomItem> list_bomitems = bomService.listNestedProcessItemsByGoodsId(pretask.getGoodsId());
//            if (list_bomitems == null || list_bomitems.isEmpty()) {
//                throw new RuntimeException(orderItem.getGoodsName() + "没有bom无法生产,请先制定bom");
//            }
//            //2.构建第一个bomItem---构建一个成品出来
//            PretaskbomItem pretaskbomItem = new PretaskbomItem();
//            pretaskbomItem.setPtId(pretask.getId());
//            pretaskbomItem.setMaterialTypes(orderItem.getMaterialTypes());
//            pretaskbomItem.setSn(orderItem.isSn());
//            pretaskbomItem.setGoodsName(orderItem.getGoodsName());
//            pretaskbomItem.setGoodsId(orderItem.getGoodsId());
//            pretaskbomItem.setSpec(orderItem.getGoodsSpec());
//            pretaskbomItem.setUnit(orderItem.getUnit());
//            pretaskbomItem.setTaskCount(pretask.getCount());
//            pretaskbomItem.setHasNodes(true);
//            pretaskbomItem.setLevel(0);
//            pretaskbomItemService.save(pretaskbomItem);
//
//            //3.构建pretaskbom
//            generatePretaskbomItems(pretask.getId(), pretask.getCount(), pretaskbomItem.getId(), list_bomitems, "", "");
//
//
//            list.add(pretask);
//        }
//        return list;
//    }
//
//
//    @Transactional
//    public void generatePretaskbomItems(long preTaskId, BigDecimal taskCount, Long pid, List<BomItem> list_items, String upperPath, String upperRatio) {
//        if (list_items == null) return;
//        list_items.forEach(bomItem -> {
//            Goods goods = goodsService.getById(bomItem.getGoodsId());
//            PretaskbomItem pretaskbomItem = new PretaskbomItem();
//            pretaskbomItem.setPtId(preTaskId);
//            pretaskbomItem.setGoodsName(goods.getName());
//            pretaskbomItem.setHasReplace(bomItem.isHasReplace());//设置可替换性
//            pretaskbomItem.setGoodsId(goods.getId());
//            pretaskbomItem.setOriginGoodsId(goods.getId());//设置原始goodsId--防止替换后--找不到原始goodsId
//            pretaskbomItem.setSpec(goods.getSpec());
//            pretaskbomItem.setMaterialTypes(goods.getMaterialTypes());
//            pretaskbomItem.setSn(goods.isSn());
////            pretaskbomItem.setSpuspecs(goods.getSpuSpecs());
//            //构建path
//            if (StrUtil.isEmptyIfStr(upperPath)) {
//                pretaskbomItem.setBomItemIdPath(bomItem.getId() + "");
//                pretaskbomItem.setBomItemRatio(bomItem.getCount() + "");
//            } else {
//                pretaskbomItem.setBomItemIdPath(upperPath + "," + bomItem.getId());
//                pretaskbomItem.setBomItemRatio(upperRatio + "," + bomItem.getCount());
//            }
//            //构建了pid
//            pretaskbomItem.setPid(pid);
//            Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
//            if (unit != null) {
//                pretaskbomItem.setUnit(unit.getName());
//            }
//            BigDecimal bg_total_task_count = taskCount.multiply(bomItem.getCount()).setScale(2, RoundingMode.HALF_UP);
//            pretaskbomItem.setTaskCount(bg_total_task_count);
//            pretaskbomItem.setHasNodes(bomItem.getList_items() != null && !bomItem.getList_items().isEmpty());
//            //设置层级
//            int level = pretaskbomItem.getBomItemIdPath().split(",").length;
//            pretaskbomItem.setLevel(level);
//            pretaskbomItemService.save(pretaskbomItem);
//            if (pretaskbomItem.isHasNodes()) {
//                generatePretaskbomItems(preTaskId, bg_total_task_count, pretaskbomItem.getId(), bomItem.getList_items(), pretaskbomItem.getBomItemIdPath(), pretaskbomItem.getBomItemRatio());
//            }
//        });
//    }
}






























