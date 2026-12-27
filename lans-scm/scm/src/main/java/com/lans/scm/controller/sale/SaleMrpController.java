package com.lans.scm.controller.sale;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.*;
import com.lans.scm.service.*;
import com.lans.scm.util.*;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/sale/mrp")
public class SaleMrpController {
    @Autowired
    OrdersSaleService ordersSaleService;
    @Autowired
    OrderItemSaleService orderItemSaleService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    TaskLlItemService taskLlItemService;
    @Autowired
    OrderItemPurchaseService orderItemPurchaseService;
    @Autowired
    DeptService deptService;
    @Autowired
    OrdersPurchaseService ordersPurchaseService;

    @Autowired
    GoodsService goodsService;
    @Autowired
    PretaskService pretaskService;
    @Autowired
    PretaskbomItemService pretaskbomItemService;
    @Autowired
    BomService bomService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    private OrdersSaleOutinvService ordersSaleOutinvService;
    @Autowired
    private OrderItemSaleinvoutService orderItemSaleinvoutService;
    @Autowired
    TaskSerialProductService taskSerialProductService;
    @Autowired
    InventoryFlowService inventoryFlowService;
    @Autowired
    InventoryZyService inventoryZyService;
    @Autowired
    SalemrpService salemrpService;
    @Autowired
    SaleMrpItemService saleMrpItemService;
    @Autowired
    private OrderItemService orderItemService;


    @GetMapping("/getMrpBySaleOutItems")
    public Result getMrpBySaleOutItems(String orderSaleIds) {

        List<OrderItemSale> list_items = orderItemSaleService.lambdaQuery().inSql(OrderItemSale::getOrderId, orderSaleIds).list();

        //如果已经全部关闭了--那么直接返回空即可
//        List<OrderItemSale> list = list_items.stream().filter(item -> !item.isOutInvClosed()).toList();
         list_items = list_items.stream().filter(item -> !item.isOutInvClosed()).toList();
         if (list_items.isEmpty()) {
             return Result.error("没有可处理的数据");
         }


        List<Integer> list_deptIds = deptService.getDeptIdsByTypes(LansTools.getEnterPriseId(), DeptType.PSZX, DeptType.ProcessingCenter);
        int enterPriseId = LansTools.getEnterPriseId();

        ArrayList<OrderItemSale> list_result = new ArrayList<>();

        //进行合并重组
        Map<Integer, List<OrderItemSale>> map_goodsId_list_items = list_items.stream().collect(Collectors.groupingBy(OrderItemSale::getGoodsId));
        for (Map.Entry<Integer, List<OrderItemSale>> entry : map_goodsId_list_items.entrySet()) {
            Integer goodsId = entry.getKey();
            List<OrderItemSale> list_goodsId_items = entry.getValue();
            OrderItemSale itemSale_first2 = list_goodsId_items.get(0);

            //拷贝一下
            OrderItemSale itemSale_copy = new OrderItemSale();
            BeanUtils.copyProperties(itemSale_first2, itemSale_copy, "id");

            //1.总的任务量
            BigDecimal count_total_task = list_goodsId_items.stream().map(OrderItemSale::getOrderCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
            itemSale_copy.setOrderCount(count_total_task);

            //3.库存可用量
            BigDecimal inventoryCount = BigDecimal.ZERO;
            List<InventoryItems> list_inventory_items = inventoryItemsService.getByGoodsAndDeptIds(goodsId, list_deptIds);
            if (!list_inventory_items.isEmpty()) {
                InventoryItems inventory_item = list_inventory_items.get(0);
                Inventory inventory = inventoryService.getById(inventory_item.getInventoryId());
                itemSale_copy.setInventoryId(inventory.getId());
                itemSale_copy.setInventoryName(inventory.getInventoryName());
                inventoryCount = new BigDecimal(inventory_item.getCount());
            }
            //设置库存量
            itemSale_copy.setInventoryCount(inventoryCount);
            //b.库存占用量
            BigDecimal inventoryZyCount = inventoryZyService.getZyCount(goodsId);
            itemSale_copy.setInventoryZyCount(inventoryZyCount);
            //c.库存可用量
            BigDecimal count_inventory_available = inventoryCount.subtract(inventoryZyCount);
            itemSale_copy.setInventoryAvailableCount(count_inventory_available);

            //4.动态计算生产量与采购量

            BigDecimal total_count_no_out = BigDecimal.ZERO;//总的未出库量
            BigDecimal total_count_out = BigDecimal.ZERO;//总的出库量
            BigDecimal count_inventory_available_temp = count_inventory_available;
            for (OrderItemSale item : list_goodsId_items) {
//                    BigDecimal count_suggest = BigDecimal.ZERO; //生产或者采购的量
                BigDecimal count_suggest_ly = BigDecimal.ZERO;
                //未出库的数量
                BigDecimal count_no_out = item.getOrderCount().subtract(item.getOutInvTotalCount());
                //总的未出库数量
                total_count_no_out = total_count_no_out.add(count_no_out);
                total_count_out = total_count_out.add(item.getOutInvTotalCount());
                if (count_inventory_available_temp.compareTo(BigDecimal.ZERO) > 0) {
                    if (count_inventory_available_temp.compareTo(count_no_out) >= 0) { //可用量够了
                        count_suggest_ly = count_no_out;
                        count_inventory_available_temp = count_inventory_available_temp.subtract(count_no_out);
                    } else {//可用量不够了--不够整个订单量
                        //需要生产的量
//                            count_suggest = item.getOrderCount().subtract(count_inventory_available_temp);//需要生产的量
                        count_suggest_ly = count_inventory_available_temp;//需要领用的量
                        count_inventory_available_temp = BigDecimal.ZERO;//库存可用量置未0
                    }
                } else {//库存不够了
//                        count_suggest = count_no_out;
                }

                item.setLyCount(count_suggest_ly);
                item.setNoOutCount(count_no_out);
            }


            //4.赋值子集
            itemSale_copy.setNoOutCount(total_count_no_out);
            itemSale_copy.setOutInvTotalCount(total_count_out);
            //总的领用量
            BigDecimal count_total_ly = list_goodsId_items.stream().map(OrderItemSale::getLyCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
            itemSale_copy.setLyCount(count_total_ly);

            //计算总的生产量,总的领用量
            BigDecimal total_count_process_purchase = total_count_no_out.subtract(count_total_ly);

            if (itemSale_copy.getMaterialTypes().contains(MaterialTypes.PURCHASE + "")) {
                //总的计划采购量 = 总的需求量 - 总的领用量
                itemSale_copy.setSuggestPurchaseCount(total_count_process_purchase);
            } else if (itemSale_copy.getMaterialTypes().contains(MaterialTypes.PROCESSSELF + "") || itemSale_copy.getMaterialTypes().contains(MaterialTypes.PROCESSOUT + "")) {
                //总的计划生产量 = 总的需求量 - 总的领用量
                itemSale_copy.setSuggestProcessCount(total_count_process_purchase);
            }


            itemSale_copy.setList_children(list_goodsId_items);
            list_result.add(itemSale_copy);

        }
        return Result.success(list_result);

    }

    @GetMapping("/getSaleOUtItemsByOrderIds")
    public Result getSaleOUtItemsByOrderIds(String orderSaleIds){
        List<Integer> list_deptIds = deptService.getDeptIdsByTypes(LansTools.getEnterPriseId(), DeptType.PSZX, DeptType.ProcessingCenter);

        List<OrderItemSale> list_items = orderItemSaleService.lambdaQuery()
                .inSql(OrderItemSale::getOrderId, orderSaleIds)
                .apply("orderCount > outInvTotalCount")//没有都完成出库的就需要
                .list();

        ArrayList<OrderItemSale> list_result = new ArrayList<>();

        //进行合并--重组
        Map<Integer, List<OrderItemSale>> map_goodsId_items = list_items.stream().collect(Collectors.groupingBy(OrderItemSale::getGoodsId));
        for (Map.Entry<Integer, List<OrderItemSale>> entry : map_goodsId_items.entrySet()) {
            Integer goodsId = entry.getKey();
            List<OrderItemSale> list_goodsId_items = entry.getValue();
            OrderItemSale itemSale_first2 = list_goodsId_items.get(0);

            //拷贝一下
            OrderItemSale itemSale_copy = new OrderItemSale();
            BeanUtils.copyProperties(itemSale_first2, itemSale_copy, "id");


            //1.库存可用量
            BigDecimal inventoryCount = BigDecimal.ZERO;
            List<InventoryItems> list_inventory_items = inventoryItemsService.getByGoodsAndDeptIds(goodsId, list_deptIds);
            if (!list_inventory_items.isEmpty()) {
                InventoryItems inventory_item = list_inventory_items.get(0);
                Inventory inventory = inventoryService.getById(inventory_item.getInventoryId());
                itemSale_copy.setInventoryId(inventory.getId());
                itemSale_copy.setInventoryName(inventory.getInventoryName());
                inventoryCount = new BigDecimal(inventory_item.getCount());
            }
            //设置库存量
            itemSale_copy.setInventoryCount(inventoryCount);

            //库存占用量  (需要减去自身占用的)

//            System.out.println("======="+itemSale_copy.getGoodsName());
//            System.out.println("库存量:"+inventoryCount.toPlainString());
            //库存占用量-----------减去自身的占用能量后
            BigDecimal count_inventory_zy_sub_self = inventoryZyService.getZyCountSubSelfBySaleItems(goodsId,list_goodsId_items);
            BigDecimal count_inventory_available = inventoryCount.subtract(count_inventory_zy_sub_self);//库存可用量
//            System.out.println("其他占用量:"+count_inventory_zy_sub_self.toPlainString());
//            System.out.println("库存量可用量:"+count_inventory_available.toPlainString());


            //设置库存可用量
            itemSale_copy.setInventoryAvailableCount(count_inventory_available);



            //2.未出库量-----与建议出库量
            BigDecimal total_count_no_out = BigDecimal.ZERO;//总的未出库量
            BigDecimal total_count_suggest_out = BigDecimal.ZERO;//总的建议出库量
            BigDecimal temp_count_inventory_available = count_inventory_available;
            for (OrderItemSale item : list_goodsId_items) {

                //详单赋值
                item.setInventoryId(itemSale_copy.getInventoryId());
                item.setInventoryName(itemSale_copy.getInventoryName());



                BigDecimal count_no_out = item.getOrderCount().subtract(item.getOutInvTotalCount());//未出库量
                item.setNoOutCount(count_no_out);//单个的未出库量
                total_count_no_out = total_count_no_out.add(count_no_out);
                if (temp_count_inventory_available.compareTo(BigDecimal.ZERO) > 0){ //库存可用量还有
                    if (temp_count_inventory_available.compareTo(count_no_out) >0 ){//完全够了
                        item.setSuggestInvOutCount(count_no_out);
                        total_count_suggest_out = total_count_suggest_out.add(count_no_out);
                        temp_count_inventory_available = temp_count_inventory_available.subtract(count_no_out);
                    }else{//库存不够
                        item.setSuggestInvOutCount(temp_count_inventory_available);
                        total_count_suggest_out = total_count_suggest_out.add(temp_count_inventory_available);
                        temp_count_inventory_available = BigDecimal.ZERO;
                    }
                }
            }

            //4.赋值子集
            itemSale_copy.setNoOutCount(total_count_no_out);//未出库量
            itemSale_copy.setSuggestInvOutCount(total_count_suggest_out);//总的建议出库量
            itemSale_copy.setList_children(list_goodsId_items);
            list_result.add(itemSale_copy);
        }
        return Result.success(list_result);
    }






    @PostMapping("/generateMrpOrder")
    @Transactional(rollbackFor = Exception.class)
    public Result generateMrpOrder(@RequestBody List<OrderItemSale> list_items, @RequestParam("projectName") String projectName) {

        //1.将采购的和生产的分别处理

        List<OrderItemSale> list_process = list_items.stream().
                filter(item -> item.getMaterialTypes()
                        .contains(MaterialTypes.PROCESSSELF + "") || item.getMaterialTypes().contains(MaterialTypes.PROCESSOUT + ""))
                .filter(item -> item.getSuggestProcessCount().compareTo(BigDecimal.ZERO) > 0)
                .toList();
        List<OrderItemSale> list_purchase = list_items.stream()
                .filter(item -> item.getMaterialTypes().contains(MaterialTypes.PURCHASE + ""))
                .filter(item -> item.getSuggestPurchaseCount().compareTo(BigDecimal.ZERO) > 0)
                .toList();

        //需要处理占用情况
        List<OrderItemSale> list_ly_items = list_items.stream().filter(item -> item.getLyCount().compareTo(BigDecimal.ZERO) > 0).toList();


        //如果projectname是空的话,自动生成一个,
        if (projectName == null || projectName.isEmpty()) {
            //需要将客户--列出来--作为项目名称
            String customerName = list_items.get(0).getCustomerName();
            projectName = customerName + "-销售订单触发生产";
        }
        ArrayList<Pretask> list_pretask = generateProcessOrder(list_process, projectName);
        OrdersPurchase purchaseOrder = generatePurchaseOrder(list_purchase, projectName);
        generateZyItems(list_ly_items);


        //saleMrp结果集
        List<OrderItemSale> list_all_detail_items = list_items.stream().flatMap(item -> item.getList_children().stream()).toList();
        String orderSaleIds = list_all_detail_items.stream().map(item -> item.getOrderId() + "").distinct().collect(Collectors.joining(","));
//        String orderItemSaleIds = list_all_detail_items.stream().map(item -> item.getId() + "").distinct().collect(Collectors.joining(","));


        //1.构建mrp结果集
        int enterPriseId = LansTools.getEnterPriseId();
        Salemrp mrp = new Salemrp();
        String code = "MRP" + DateUtils.get_hms();
        mrp.setName(projectName);
        mrp.setCode(code);
        mrp.setSaleOrderCount(orderSaleIds.split(",").length);
        mrp.setSaleOrderIds(orderSaleIds);
        mrp.setEnterpriseId(enterPriseId);
        String ptIds = list_pretask.stream().map(item -> item.getId() + "").collect(Collectors.joining(","));
        mrp.setPtIds(ptIds);
        mrp.setSgId(purchaseOrder.getId());
        salemrpService.save(mrp);
        //2.构建mrp详情
        for (OrderItemSale itemSale : list_items) {
            SaleMrpItem item = new SaleMrpItem();
            List<OrderItemSale> list_details = itemSale.getList_children();
            String saleItemIds = list_details.stream().map(item2 -> item2.getId() + "").distinct().collect(Collectors.joining(","));
            item.setSaleItemIds(saleItemIds);
            item.setLyCount(itemSale.getLyCount());
            item.setPurchaseCount(itemSale.getSuggestPurchaseCount());
            item.setProcessCount(itemSale.getSuggestProcessCount());
            item.setGoodsId(itemSale.getGoodsId());
            item.setInventoryAvailableCount(itemSale.getInventoryAvailableCount());
            item.setRequireCount(itemSale.getNoOutCount());
            item.setOutInvCount(itemSale.getOutInvTotalCount());//总的出库量
            item.setOrderId(mrp.getId());
            saleMrpItemService.save(item);
        }

        //设置这些订单--执行了mrp运算
        boolean update = ordersSaleService.lambdaUpdate()
                .set(OrdersSale::getSaleMrpId, mrp.getId())
                .set(OrdersSale::getSaleMrpCode, mrp.getCode())
                .inSql(OrdersSale::getId, orderSaleIds)
                .update();

        return Result.success();
    }

    @GetMapping("/getMrpById")
    public Result getMrpById(Long mrpId) {
        ArrayList<OrderItemSale> list_result = new ArrayList<>();
        Salemrp mrp = salemrpService.getById(mrpId);
        //查找他对应的销售单
        List<OrderItemSale> list_items = orderItemSaleService.lambdaQuery().inSql(OrderItemSale::getOrderId, mrp.getSaleOrderIds()).list();
        //进行合并重组
        Map<Integer, List<OrderItemSale>> map_goodsId_list_items = list_items.stream().collect(Collectors.groupingBy(OrderItemSale::getGoodsId));
        for (Map.Entry<Integer, List<OrderItemSale>> entry : map_goodsId_list_items.entrySet()) {
            List<OrderItemSale> list_goods_items = entry.getValue();
            OrderItemSale itemSale_first2 = entry.getValue().get(0);

            //拷贝一下
            OrderItemSale itemSale_copy = new OrderItemSale();
            BeanUtils.copyProperties(itemSale_first2, itemSale_copy);



            //在mrp中查找对应的销售详单
            List<SaleMrpItem> list_mrp_items = saleMrpItemService.lambdaQuery().eq(SaleMrpItem::getGoodsId, itemSale_copy.getGoodsId())
                    .apply("find_in_set({0},saleItemIds) > 0", itemSale_copy.getId()).list();
            if (!list_mrp_items.isEmpty()){
                SaleMrpItem item_mrp = list_mrp_items.get(0);
                itemSale_copy.setInventoryAvailableCount(item_mrp.getInventoryAvailableCount());
                itemSale_copy.setNoOutCount(item_mrp.getRequireCount());
                itemSale_copy.setOutInvTotalCount(item_mrp.getOutInvCount());
                itemSale_copy.setSuggestProcessCount(item_mrp.getProcessCount());
                itemSale_copy.setSuggestPurchaseCount(item_mrp.getPurchaseCount());
                itemSale_copy.setLyCount(item_mrp.getLyCount());
                itemSale_copy.setList_children(list_goods_items);


                //需求量

                list_result.add(itemSale_copy);
            }
        }
        mrp.setList_sale_items(list_result);
        return Result.success(mrp);
    }


    @Transactional(rollbackFor = Exception.class)
    public void generateZyItems(List<OrderItemSale> list_zy_items) {
        //采购的占用-----在入库时候依据requireCount转换占用
        int enterPriseId = LansTools.getEnterPriseId();
        for (OrderItemSale item_sale_zy : list_zy_items) {
            InventoryZy item = new InventoryZy();
            item.setGoodsId(item_sale_zy.getGoodsId());
            item.setCount(item_sale_zy.getLyCount());
            item.setEnterpriseId(enterPriseId);

            List<OrderItemSale> list_detail_item_sales = item_sale_zy.getList_children();
            String saleItemIds = list_detail_item_sales.stream().map(item2 -> item2.getId() + "").collect(Collectors.joining(","));
            item.setSaleItemIds(saleItemIds);
            //然后进行保存
            inventoryZyService.save(item);
            //更新销售详单中占用关系
            for (OrderItemSale item_sle_detail : list_detail_item_sales) {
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

    @Transactional(rollbackFor = Exception.class)
    public OrdersPurchase generatePurchaseOrder(List<OrderItemSale> list_purchase_items, String projectName) {
        if (list_purchase_items.isEmpty()){
            return  new OrdersPurchase();
        }
        int enterPriseId = LansTools.getEnterPriseId();

        OrdersPurchase ordersPurchase = new OrdersPurchase();
        String code = "CGSQS" + DateUtils.get_hms();//生成采购申请单
        ordersPurchase.setCode(code);
        long purchase_count = list_purchase_items.stream().map(OrderItemSale::getGoodsId).distinct().count();


        ordersPurchase.setCount((int) purchase_count);
        ordersPurchase.setEnterpriseId(enterPriseId);
        ordersPurchase.setType(PurchaseType.request);


        //3.获取销售单ids
        List<OrderItemSale> list_all_detail_items = list_purchase_items.stream().flatMap(item -> item.getList_children().stream()).toList();
        String orderSaleIds = list_all_detail_items.stream().map(item -> item.getOrderId() + "").distinct().collect(Collectors.joining(","));
        String orderItemSaleIds = list_all_detail_items.stream().map(item -> item.getId() + "").distinct().collect(Collectors.joining(","));
        //设置关联关系
        ordersPurchase.setOrderSaleIds(orderSaleIds);
        ordersPurchase.setOrderItemSaleIds(orderItemSaleIds);



        ordersPurchase.setFromType(OrderStateUtils.getOrderPurchaseFromType(ordersPurchase));

        ordersPurchaseService.save(ordersPurchase);

        //每个item都是单独的一个货品------上一个接口中已经做了聚合
        for (OrderItemSale item_sale : list_purchase_items) {
            OrderItemPurchase orderItemPurchase = new OrderItemPurchase();
            orderItemPurchase.setGoodsId(item_sale.getGoodsId());
            orderItemPurchase.setGoodsName(item_sale.getGoodsName());
            orderItemPurchase.setUnit(item_sale.getGoodsUnit());
            orderItemPurchase.setSpec(item_sale.getGoodsSpec());
            orderItemPurchase.setMultiUnit(item_sale.isMultiUnit());//多单位传导
            orderItemPurchase.setEnterpriseId(enterPriseId);
            orderItemPurchase.setMaterialTypes(item_sale.getMaterialTypes());
            orderItemPurchase.setOrderId(ordersPurchase.getId());//关联id

            orderItemPurchase.setType(PurchaseType.request);

            orderItemPurchase.setPurchaseCount(item_sale.getSuggestPurchaseCount());//采购量
            //计算占用量 = 需求量 - 领用量
            BigDecimal count_zy = item_sale.getNoOutCount().subtract(item_sale.getLyCount());
            orderItemPurchase.setZyCount(count_zy);

//            orderItemPurchase.setRequireCount(item_sale.getNoOutCount());//所需量---这里的所需量就是占用量--当入库时候,需要转成库存的占用量

            //设置关联关系
            List<OrderItemSale> list_detail_item_sales = item_sale.getList_children();
            String item_sale_ids = list_detail_item_sales.stream().map(item -> "" + item.getId()).distinct().collect(Collectors.joining(","));
            //设置orderSale的id
            String order_sale_ids = list_detail_item_sales.stream().map(item -> "" + item.getOrderId()).distinct().collect(Collectors.joining(","));
            orderItemPurchase.setOrderSaleIds(order_sale_ids);
            orderItemPurchase.setOrderItemSaleIds(item_sale_ids);
            orderItemPurchase.setRequireCount(item_sale.getNoOutCount());


            //设置--对应门店采购详单id----总部自建的销售订单没有门店来源,此处不落值
            String mdOrderItemIds = list_detail_item_sales.stream().map(OrderItemSale::getFromOrderItemId)
                    .filter(Objects::nonNull).distinct().map(String::valueOf).collect(Collectors.joining(","));
            orderItemPurchase.setFromMdOrderItemIds(StrUtil.isEmptyIfStr(mdOrderItemIds) ? null : mdOrderItemIds);


            //计算采购中是否有占用量   =    需求量 > 领用量-------那么触发的采购就有占用的
            List<OrderItemSale> list_detail_item_sales_zy = list_detail_item_sales.stream().filter(item -> item.getNoOutCount().compareTo(item.getLyCount()) > 0).toList();
            if (!list_detail_item_sales_zy.isEmpty()) {
                String item_sale_zy_ids = list_detail_item_sales_zy.stream().map(item -> item.getId() + "").collect(Collectors.joining(","));
                orderItemPurchase.setOrderItemSaleIdsZy(item_sale_zy_ids);
            }


            orderItemPurchaseService.save(orderItemPurchase);




            //2.销售订单状态更新---更新为完成中---不再是未启动
            boolean update1 = ordersSaleService.lambdaUpdate().set(OrdersSale::getExecuteState, OrderExecuteState.executing)
                    .inSql(OrdersSale::getId, orderSaleIds).update();

            //2.修改销售详单---销售详单--关联 Pretask
//            boolean update = orderItemSaleService.lambdaUpdate()
//                    .set(OrderItemSale::getPurchaseItemId, orderItemPurchase.getId())
//                    .inSql(OrderItemSale::getId, orderItemSaleIds).update();

            for (OrderItemSale item : list_detail_item_sales) {
                //需要回写领用字段
                boolean update = orderItemSaleService.lambdaUpdate()
                        .set(OrderItemSale::getPurchaseItemId, orderItemPurchase.getId())
                        .set(OrderItemSale::getLyCount, item.getLyCount())
                        .set(OrderItemSale::getMrpRequireCount, item.getNoOutCount())
                        .eq(OrderItemSale::getId, item.getId()).update();
            }
        }
        return ordersPurchase;
    }

    @Transactional(rollbackFor = Exception.class)
    public ArrayList<Pretask> generateProcessOrder(List<OrderItemSale> list_process_items, String projectName) {

        //下面会返回一个空的集合--如果集合为空
//        if (list_process_items.isEmpty()){
//            return new ArrayList<>();
//        }

        int enterPriseId = LansTools.getEnterPriseId();
        ArrayList<Pretask> list = new ArrayList<>();
        String hms = DateUtils.get_hms();
        //每个item都是单独的一个货品------上一个接口中已经做了聚合
        for (OrderItemSale item_sale_process : list_process_items) {
            Pretask pretask = new Pretask();
            String code = "PT" + hms + item_sale_process.getGoodsId();//因为货品已经做了聚合--所以code是不会重复的
            pretask.setCode(code);
            pretask.setMaterialTypes(item_sale_process.getMaterialTypes());
            pretask.setSn(item_sale_process.isSn());
            pretask.setGoodsId(Long.valueOf(item_sale_process.getGoodsId()));
            pretask.setGoodsName(item_sale_process.getGoodsName());
            pretask.setSpec(item_sale_process.getGoodsSpec());
            pretask.setUnit(item_sale_process.getGoodsUnit());
            pretask.setEnterpriseId(enterPriseId);
            pretask.setName(projectName);//项目名称
            pretask.setCount(item_sale_process.getSuggestProcessCount());//设置生产量
            pretask.setLyCount(item_sale_process.getLyCount());//有一个领用量了---只是一个标记

            //占用量 = 需求量 - 领用量
            BigDecimal count_zy = item_sale_process.getNoOutCount().subtract(item_sale_process.getLyCount());
            pretask.setZyCount(count_zy);
            List<OrderItemSale> list_detail_sale_items = item_sale_process.getList_children();


            String item_sale_ids = list_detail_sale_items.stream().map(item -> "" + item.getId()).distinct().collect(Collectors.joining(","));
            pretask.setOrderItemSaleIds(item_sale_ids);
            //设置orderSale的id
            String order_sale_ids = list_detail_sale_items.stream().map(item -> "" + item.getOrderId()).distinct().collect(Collectors.joining(","));
            pretask.setOrderSaleIds(order_sale_ids);
            pretaskService.save(pretask);

            //2.销售订单状态更新---更新为完成中---不再是未启动
            boolean update1 = ordersSaleService.lambdaUpdate().set(OrdersSale::getExecuteState, OrderExecuteState.executing)
                    .inSql(OrdersSale::getId, order_sale_ids).update();

//            //3.修改销售详单---销售详单--关联 Pretask
//            boolean update = orderItemSaleService.lambdaUpdate()
//                    .set(OrderItemSale::getPtId, pretask.getId())
//                    .inSql(OrderItemSale::getId, item_sale_ids).update();
            for (OrderItemSale item : list_detail_sale_items) {
                //需要回写领用字段
                boolean update = orderItemSaleService.lambdaUpdate()
                        .set(OrderItemSale::getPtId, pretask.getId())
                        .set(OrderItemSale::getLyCount, item.getLyCount())
                        .set(OrderItemSale::getMrpRequireCount, item.getNoOutCount())
                        .eq(OrderItemSale::getId, item.getId()).update();
            }
            //todo 后续可以考虑将此步骤放到独立任务---确定bom时候执行
            List<BomItem> list_bomitems = bomService.listNestedProcessItemsByGoodsId(pretask.getGoodsId());
            if (list_bomitems == null || list_bomitems.isEmpty()) {
//                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                throw new RuntimeException(item_sale_process.getGoodsName() + "没有bom无法生产,请先制定bom");
            }
            //2.构建第一个bomItem---构建一个成品出来
            PretaskbomItem pretaskbomItem = new PretaskbomItem();
            pretaskbomItem.setPtId(pretask.getId());
            pretaskbomItem.setMaterialTypes(item_sale_process.getMaterialTypes());
            pretaskbomItem.setSn(item_sale_process.isSn());
            pretaskbomItem.setGoodsName(item_sale_process.getGoodsName());
            pretaskbomItem.setGoodsId(item_sale_process.getGoodsId());
            pretaskbomItem.setSpec(item_sale_process.getGoodsSpec());
            pretaskbomItem.setUnit(item_sale_process.getGoodsUnit());
            pretaskbomItem.setTaskCount(pretask.getCount());
            pretaskbomItem.setHasNodes(true);
            pretaskbomItem.setLevel(0);
            pretaskbomItemService.save(pretaskbomItem);

            //3.构建pretaskbom
            generatePretaskbomItems(pretask.getId(), pretask.getCount(), pretaskbomItem.getId(), list_bomitems, "", "");


            list.add(pretask);
        }
        return list;
    }

    @PostMapping("/generateInvOutOrder")
    @Transactional(rollbackFor = Exception.class)
    public Result generateInvOutOrder(@RequestParam("lineClosed") boolean lineClosed,@RequestBody List<OrderItemSale> list_item_sales) {
        //1.一个客户对应对应一个销售出库单
        int enterPriseId = LansTools.getEnterPriseId();
        Map<Long, List<OrderItemSale>> map_saleId_list_items = list_item_sales.stream().collect(Collectors.groupingBy(OrderItemSale::getOrderId));
        for (Map.Entry<Long, List<OrderItemSale>> entry : map_saleId_list_items.entrySet()) {
//            Integer customerId = entry.getKey();
            Long saleId = entry.getKey();
            List<OrderItemSale> list_items = entry.getValue();
            OrderItemSale item_first = list_items.get(0);
            //2.需要考虑到多次出库----每出一次--对应一个销售出库单
            //1.计算金额
            BigDecimal order_sum = BigDecimal.ZERO;
            for (OrderItemSale itemSale : list_items) {
                BigDecimal item_sum = itemSale.getPrice().multiply(itemSale.getSuggestInvOutCount());
                order_sum = order_sum.add(item_sum);
            }

            //构建销售出库单
            OrdersSaleOutinv order = new OrdersSaleOutinv();
            order.setDbilldate(new Date());
            order.setCode("IO-" + DateUtils.get_hms() + saleId);
            order.setSum(order_sum);

            //销售品的数量
            //将配件的数量剔除掉
//            long count_sale = list_items.stream().filter(goods -> !goods.getMaterialTypes()
//                            .contains(MaterialTypes.SALE_ATTACH + ""))
//                    .count();
            BigDecimal count_sale = list_items.stream().filter(goods -> !goods.getMaterialTypes().contains(MaterialTypes.SALE_ATTACH + ""))
                    .map(OrderItemSale::getSuggestInvOutCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
            order.setCount(count_sale);

            order.setCountTotal((long) list_items.size());

//            order.setOrderSaleIds(saleId.toString());
            order.setOrderSaleId(saleId);
            //查询销售订单的单号
            OrdersSale ordersSale = ordersSaleService.getById(saleId);
//            order.setOrderSaleCodes(ordersSale.getCode());
            order.setOrderSaleCode(ordersSale.getCode());


            //设置客户
//            order.setCustomerId(customerId);
            order.setCustomerId(ordersSale.getCustomerId());
            order.setSettleCustomerId(ordersSale.getSettleCustomerId());//结算单位
            order.setSettleCustomerName(ordersSale.getSettleCustomerName());//结算单位
            order.setEnterpriseId(enterPriseId);//手动设置
            order.setCustomerName(item_first.getCustomerName());
            //2.保存单据
            ordersSaleOutinvService.save(order);

            //3.构建详单
            for (OrderItemSale item_sale : list_items) {
                BigDecimal item_sum = item_sale.getPrice().multiply(item_sale.getSuggestInvOutCount());
                OrderItemSaleOut itemout = new OrderItemSaleOut();
                itemout.setGoodsName(item_sale.getGoodsName());
                itemout.setGoodsId(item_sale.getGoodsId());
                itemout.setGoodsSpec(item_sale.getGoodsSpec());
                itemout.setGoodsUnit(item_sale.getGoodsUnit());
                itemout.setOrderCount(item_sale.getOrderCount());//销售量
//                itemout.setInventoryCount(item_sale.getInventoryCount());//库存量
                itemout.setPrice(item_sale.getPrice());//价格
                itemout.setDeliveryDate(item_sale.getDeliveryDate());//交货日期
                itemout.setMaterialTypes(item_sale.getMaterialTypes());//物料属性
                itemout.setSn(item_sale.isSn());//是否是序列
                itemout.setPrice(item_sale.getPrice());//价格
                //设置金额
                itemout.setSum(item_sum);
                itemout.setInvOutCount(item_sale.getSuggestInvOutCount());//出库量
                //仓库信息
                itemout.setInventoryId(item_sale.getInventoryId());
                itemout.setInventoryName(item_sale.getInventoryName());

                //关联关系
                itemout.setSaleType(item_sale.getSaleType());
                itemout.setTempId(item_sale.getTempId());
                itemout.setTempPid(item_sale.getTempPid());


                //序列号
                if (item_sale.isSn()) {
                    List<Long> list_serial_product_ids = item_sale.getList_serial_product_ids();
                    if (list_serial_product_ids != null && !list_serial_product_ids.isEmpty()) {
                        taskSerialProductService.updateOutTypes(list_serial_product_ids, TaskSerialOutType.OUT_TYPE_SALE);
                        String serialCodeIds = list_serial_product_ids.stream().map(id -> "" + id).collect(Collectors.joining(","));
                        itemout.setSerialCodeIds(serialCodeIds);
                        //将序列号查询出来
                        String serialCodes = taskSerialProductService.lambdaQuery()
                                .in(TaskSerialProduct::getId, list_serial_product_ids)
                                .list()
                                .stream().map(TaskSerialProduct::getSerialCode).collect(Collectors.joining(","));
                        itemout.setSerialCodes(serialCodes);
                    }
                }
                //关联关系
                itemout.setOrderId(order.getId());
                itemout.setSaleItemId(item_sale.getId());//关联销售详单
                //保存详单
                orderItemSaleinvoutService.save(itemout);

                //4.更新销售详单上的累计出库量
                BigDecimal outInvTotalCount = item_sale.getOutInvTotalCount().add(item_sale.getSuggestInvOutCount());//累计出库量





                LambdaUpdateWrapper<OrderItemSale> wrapper = new LambdaUpdateWrapper<OrderItemSale>()
                        .set(OrderItemSale::getOutInvTotalCount, outInvTotalCount)
                        .eq(OrderItemSale::getId, item_sale.getId());

                //判断销售详单------是否要手动关闭
                boolean curr_line_out_inv_closed = false;
                if (lineClosed){//1.是的话---直接关闭即可
                    curr_line_out_inv_closed = true;
                    wrapper.set(OrderItemSale::isOutInvClosed,lineClosed);
                }else{//2.不是手动关闭---那么就比较数量----进行设置是否该关闭了
                    curr_line_out_inv_closed = outInvTotalCount.compareTo(item_sale.getOrderCount()) >= 0;
                    wrapper.set(OrderItemSale::isOutInvClosed,curr_line_out_inv_closed);
                }
                //这个销售是否该关闭了
                item_sale.setOutInvClosed(curr_line_out_inv_closed);




                if (MaterialTypes.isPurchase(item_sale.getMaterialTypes())) { //采购
//                    item_sale.setPurchaseState(OrderSaleState.PURCHASE_ALL_OUT_STORE);
                    wrapper.set(OrderItemSale::getPurchaseState, OrderSaleState.PURCHASE_ALL_OUT_STORE);
                } else if (MaterialTypes.isProcess(item_sale.getMaterialTypes())) {//生产
                    if (outInvTotalCount.compareTo(item_sale.getOrderCount()) >= 0) {
//                        item_sale.setProcessState(OrderSaleState.PROCESS_ALL_OUT_STORE);
                        wrapper.set(OrderItemSale::getProcessState, OrderSaleState.PROCESS_ALL_OUT_STORE);
                    } else {
//                        item_sale.setProcessState(OrderSaleState.PROCESS_PART_OUT_STORE);
                        wrapper.set(OrderItemSale::getProcessState, OrderSaleState.PROCESS_PART_OUT_STORE);
                    }
                }

                orderItemSaleService.update(wrapper);

                //5.更新仓库数量
                List<InventoryItems> list_inventoryItems = inventoryItemsService.lambdaQuery().eq(InventoryItems::getGoodsId, item_sale.getGoodsId())
                        .eq(InventoryItems::getInventoryId, item_sale.getInventoryId()).list();
                if (!list_inventoryItems.isEmpty()) {
                    InventoryItems inventoryItems = list_inventoryItems.get(0);
                    //计算并更新库存量
                    BigDecimal count_inventory_remain = new BigDecimal(inventoryItems.getCount()).subtract(item_sale.getSuggestInvOutCount());
                    inventoryItemsService.lambdaUpdate()
                            .set(InventoryItems::getCount, count_inventory_remain.toPlainString())
                            .eq(InventoryItems::getId, inventoryItems.getId())
                            .update();

                    //给出库详单上增加动态的库存量
                    orderItemSaleinvoutService.lambdaUpdate()
//                            .set(OrderItemSaleOut::getInventoryCount, count_inventory_remain.toPlainString())
                            .set(OrderItemSaleOut::getInventoryCount, inventoryItems.getCount())
                            .eq(OrderItemSaleOut::getId, itemout.getId())
                            .update();
                    //增加流水记录
                    inventoryFlowService.saveBySaleOutItem(order, itemout, inventoryItems);
                }
            }

            //5.检查是否整单都完成出库了呢
            //检查--销售单是否整单都完成出库了呢
            List<OrderItemSale> list_order_items_sale = orderItemSaleService.lambdaQuery().eq(OrderItemSale::getOrderId, saleId).list();
            boolean allMatch_invout = list_order_items_sale.stream()
                    .allMatch(item_sale ->
//                            item_sale.isOutInvClosed() || Objects.equals(item_sale.getOutInvTotalCount(), item_sale.getOrderCount()));
                            //手动关闭的算完成----- 已出去的量大于等于订单量
                            item_sale.isOutInvClosed() || item_sale.getOutInvTotalCount().compareTo(item_sale.getOrderCount())>= 0 );
            int executeState = allMatch_invout ? OrderExecuteState.executed : OrderExecuteState.executing;
            ordersSaleService.lambdaUpdate()
                    .set(OrdersSale::getFinalInvOutTime,allMatch_invout ? new Date():null)
                    .set(OrdersSale::isAllToChuku, allMatch_invout)//全部出库了
                    .set(OrdersSale::getExecuteState, executeState)//设置状态
                    .eq(OrdersSale::getId, saleId).update();
        }

        //占用量进行扣减---对应的门店详单--反写配送方式
        for (OrderItemSale item_sale : list_item_sales) {
            inventoryZyService.subZyCountBySaleOutInv(item_sale);
            //已经完成出库----那么如果门店的配送方式还没有配置----那么就可以回写了
            if (item_sale.getFromOrderItemId() != null){
                orderItemService.lambdaUpdate()
                        .eq(OrderItem::getId, item_sale.getFromOrderItemId())
                        .eq(OrderItem::getDeliveryType, DeliveryType.NOSETTING)
                        .set(OrderItem::getDeliveryType, DeliveryType.ZHISONG)
                        .update();
            }
        }
        return Result.success();

    }

    @Transactional
    public void generatePretaskbomItems(long preTaskId, BigDecimal taskCount, Long pid, List<BomItem> list_items, String upperPath, String upperRatio) {
        if (list_items == null) return;
        list_items.forEach(bomItem -> {
            Goods goods = goodsService.getById(bomItem.getGoodsId());
            PretaskbomItem pretaskbomItem = new PretaskbomItem();
            pretaskbomItem.setPtId(preTaskId);
            pretaskbomItem.setGoodsName(goods.getName());
            pretaskbomItem.setHasReplace(bomItem.isHasReplace());//设置可替换性
            pretaskbomItem.setGoodsId(goods.getId());
            pretaskbomItem.setOriginGoodsId(goods.getId());//设置原始goodsId--防止替换后--找不到原始goodsId
            pretaskbomItem.setSpec(goods.getSpec());
            pretaskbomItem.setMaterialTypes(goods.getMaterialTypes());
            pretaskbomItem.setSn(goods.isSn());
//            pretaskbomItem.setSpuspecs(goods.getSpuSpecs());
            //构建path
            if (StrUtil.isEmptyIfStr(upperPath)) {
                pretaskbomItem.setBomItemIdPath(bomItem.getId() + "");
                pretaskbomItem.setBomItemRatio(bomItem.getCount() + "");
            } else {
                pretaskbomItem.setBomItemIdPath(upperPath + "," + bomItem.getId());
                pretaskbomItem.setBomItemRatio(upperRatio + "," + bomItem.getCount());
            }
            //构建了pid
            pretaskbomItem.setPid(pid);
            Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
            if (unit != null) {
                pretaskbomItem.setUnit(unit.getName());
            }
            BigDecimal bg_total_task_count = taskCount.multiply(bomItem.getCount()).setScale(2, RoundingMode.HALF_UP);
            pretaskbomItem.setTaskCount(bg_total_task_count);
            pretaskbomItem.setHasNodes(bomItem.getList_items() != null && !bomItem.getList_items().isEmpty());
            //设置层级
            int level = pretaskbomItem.getBomItemIdPath().split(",").length;
            pretaskbomItem.setLevel(level);
            pretaskbomItemService.save(pretaskbomItem);
            if (pretaskbomItem.isHasNodes()) {
                generatePretaskbomItems(preTaskId, bg_total_task_count, pretaskbomItem.getId(), bomItem.getList_items(), pretaskbomItem.getBomItemIdPath(), pretaskbomItem.getBomItemRatio());
            }
        });
    }
}










































