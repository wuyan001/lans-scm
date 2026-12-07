package com.lans.scm.controller.psview;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.OrderItemState;
import com.lans.scm.common.OrderType;
import com.lans.scm.common.GoodsSourceType;
import com.lans.scm.json.BuhuoPojo;
import com.lans.scm.json.mobile.OrderPojo;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderItemUtils;
import com.lans.scm.util.OrderUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@RequestMapping("/psmd/sg")
@RestController
public class MdSgOrderController {
    @Autowired
    SupplierService supplierService;
    @Autowired
    OrderService orderService;
    @Autowired
    DeptService deptService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    InventoryService inventoryService;


    //配送中心--获取合同采购的数量,询价采购的数量,仓配的数量
    @GetMapping("/listEveryTypeCount")
    public Result listEveryTypeCount(String plainTime) {
        List<Integer> list_result = new ArrayList<>();
        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());
        LambdaQueryWrapper<OrderItem> eq = new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getSupplierId, supplier_pszx.getId())
                .like(OrderItem::getPlainTime, plainTime)
                .eq(OrderItem::getOrderType, OrderType.SG)
                .orderByDesc(OrderItem::getId);

        List<OrderItem> list = orderItemService.list(eq);
        //1.合同采购的数量
        Set<Integer> set_hetong = new HashSet<>();
        Set<Integer> set_xunjia = new HashSet<>();
        Set<Integer> set_cangpei = new HashSet<>();

        for (OrderItem item : list) {
            Integer goodsId = item.getGoodsId();
            if (item.getSupplierId() ==item.getSupplierId2()){//仓库的
                if (!set_cangpei.contains(goodsId)){
                    set_cangpei.add(goodsId);
                }
            }else if (item.isDailyXj()){//日询价的
                if (!set_xunjia.contains(goodsId)){
                    set_xunjia.add(goodsId);
                }
            }else{//合同的
                if (!set_hetong.contains(goodsId)){
                    set_hetong.add(goodsId);
                }
            }
        }
        list_result.add(set_hetong.size());
        list_result.add(set_xunjia.size());
        list_result.add(set_cangpei.size());
        return Result.success(list_result);
    }

    @GetMapping("/listSgOrders")
    public Result listSgOrders(String plainTime) {
        List<OrderPojo> list_result = new ArrayList<>();
        //获取配送中心
        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());

        //会有多家门店----虚拟构建
        List<OrderItem> list = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderType, OrderType.SG)
                .like(OrderItem::getPlainTime, plainTime)
                .eq(OrderItem::getSupplierId, supplier_pszx.getId()));
        //以门店区分
        Map<Integer, List<OrderItem>> map_mdId_list = list.stream().collect(Collectors.groupingBy(OrderItem::getMdId));
        map_mdId_list.forEach((mdId, list_order_items) -> {
            Dept dept_md = deptService.getById(mdId);
            //虚拟构建订单
            OrderPojo pojo = new OrderPojo();
            pojo.setMdName(dept_md.getDeptName());
            pojo.setMdId(dept_md.getId());
            //品种数
            long count_goods = list_order_items.stream().map(OrderItem::getGoodsId).distinct().count();
            pojo.setCount_orderitem(count_goods + "");
            //订货金额
            BigDecimal orderSum = OrderUtils.getOrderSum(list_order_items);
            pojo.setSum(orderSum.toPlainString());
            //到货日期
            pojo.setPlainTime(plainTime);
            pojo.setLinkman(dept_md.getManager());//联系人
            pojo.setLinkmanmobile(dept_md.getPhone());//联系电话
            list_result.add(pojo);
        });
        return Result.success(list_result);
    }


//    @GetMapping("/listSgDetail")
//    public Result listSgDetail(int mdId, String plainTime) {
//
//        ArrayList<OrderItem> list_result = new ArrayList<>();
//        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());
//
//        List<OrderItem> list = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
//                .eq(OrderItem::getOrderType, OrderType.SG)
//                .like(OrderItem::getPlainTime, plainTime)
//                .eq(OrderItem::getMdId, mdId)
//                //已关单的或者配送中心日采的
////                .and(wrapper->wrapper.ne(OrderItem::getState,OrderItemState.INIT).or().gt(OrderItem::getSupplierId2,0))
//                .eq(OrderItem::getSupplierId, supplier_pszx.getId()));
//        //一个门店的---同一个货品可能在多档口下单了
//        Map<Integer, List<OrderItem>> map_goodsId_list = list.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));
//        map_goodsId_list.forEach((goodsId, list_order_items) -> {
//            OrderItem orderItem = list_order_items.get(0);
//            //计算订货量
//            BigDecimal bg_hb_orderCount_with_ratio = OrderItemUtils.getItemsOrderCountWithRatio(list_order_items);
//            BigDecimal bg_hb_orderCount_without_ratio = OrderItemUtils.getItemsOrderCountWithoutRaito(list_order_items);
//            orderItem.setOrderCount(bg_hb_orderCount_without_ratio.toPlainString()); //订货的
//            orderItem.setOrderCountWithRaio(bg_hb_orderCount_with_ratio.toPlainString());//转换后的
//            BigDecimal bg_goodsPrice_with_ratio = OrderItemUtils.getItemGoodsPriceWithPrice(orderItem);
//            orderItem.setDhGoodsPrice(bg_goodsPrice_with_ratio.toPlainString());
//            //计算金额
//            BigDecimal orderItemSum = OrderItemUtils.getItemOrderSumWithRatio(orderItem);
//            orderItem.setSum(orderItemSum.toPlainString());
//            list_result.add(orderItem);
//        });
//
//        OrderPojo pojo = new OrderPojo();
//        pojo.setPlainTime(plainTime);
//        Dept dept_md = deptService.getById(mdId);
//        pojo.setMdName(dept_md.getDeptName());
//        pojo.setLinkman(dept_md.getManager());
//        pojo.setLinkmanmobile(dept_md.getPhone());
//        //品种数
//        pojo.setCount_orderitem(list_result.size()+"");
//        //金额
//        BigDecimal orderSum = OrderUtils.getOrderSum(list_result);
//        pojo.setSum(orderSum.toPlainString());
//            pojo.setList_orderitems(list_result);
//        return  Result.success(pojo);
//    }


    @GetMapping("/listCollectGoods")
    public Result listCollectGoods(String plainTime) { //多个食堂

        List<OrderItem> list_result = new ArrayList<>();


        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());
        LambdaQueryWrapper<OrderItem> eq = new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getSupplierId, supplier_pszx.getId())
                .like(OrderItem::getPlainTime, plainTime)
                .eq(OrderItem::getOrderType, OrderType.SG)
                //已关单的或者配送中心日采的
//                .and(wrapper->wrapper.ne(OrderItem::getState,OrderItemState.INIT).or().gt(OrderItem::getSupplierId2,0))
                .orderByDesc(OrderItem::getId);

        List<OrderItem> list = orderItemService.list(eq);

        Map<Integer, List<OrderItem>> map_goodsId_list = list.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));

        for (List<OrderItem> list_order_items : map_goodsId_list.values()) {
            //统一设置
            OrderItem orderItem = list_order_items.get(0);
            list_result.add(orderItem);
            //订货数量
            BigDecimal orderItemsCount = OrderItemUtils.getItemsOrderCountWithRatio(list_order_items);
            orderItem.setOrderCount(orderItemsCount.toPlainString());
            //设置subids
            String list_sub_ids = list_order_items.stream().map(item -> item.getId() + "").collect(Collectors.joining(","));
            orderItem.setSubids(list_sub_ids);
            //计算订货金额---这个金额区分为进价金额和售价金额
//            BigDecimal orderSum = OrderUtils.getOrderSum(list_order_items);
//            orderItem.setSum(orderSum.toPlainString());
            //门店数量
            long count_md = list_order_items.stream().map(OrderItem::getMdId).distinct().count();
            orderItem.setMdCount(count_md + "");
            //判断是直送还是代送
            if (orderItem.getGoodsSource() == GoodsSourceType.WAREHOUSE) { //直送
                orderItem.setSupplierName(supplier_pszx.getSupplierName());
            } else if (orderItem.getGoodsSource() == GoodsSourceType.EXTERPURCHASE) {//代送
                if (orderItem.getSupplierId2() > 0){
                    Supplier supplier_zb = supplierService.getById(orderItem.getSupplierId2());
                    orderItem.setSupplierName(supplier_zb.getSupplierName());
                }
            }
        }
        list_result.sort(Comparator.comparing(OrderItem::getSupplierId2));

        return Result.success(list_result);
    }


    @GetMapping("/getCangPeiCollectItemWithInventory")
    public Result getCangPeiCollectItemWithInventory(String plainTime) {
        List<OrderItem> list_result = new ArrayList<>();
        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());
        LambdaQueryWrapper<OrderItem> eq = new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getSupplierId, supplier_pszx.getId())
                .eq(OrderItem::getSupplierId2, supplier_pszx.getId())  //放宽检测
                .like(OrderItem::getPlainTime, plainTime)
//                .eq(OrderItem::getOrderType, OrderType.CGYS)
                .eq(OrderItem::getOrderType, OrderType.SG)
                .eq(OrderItem::getGoodsSource, GoodsSourceType.WAREHOUSE) //只要直送的
                .orderByDesc(OrderItem::getId);

        List<OrderItem> list = orderItemService.list(eq);

        Map<Integer, List<OrderItem>> map_goodsId_list = list.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));

        for (List<OrderItem> list_order_items : map_goodsId_list.values()) {
            //统一设置
            OrderItem orderItem = list_order_items.get(0);
            list_result.add(orderItem);
            //订货数量
            BigDecimal orderItemsCount = OrderItemUtils.getItemsOrderCountWithRatio(list_order_items);
            orderItem.setOrderCount(orderItemsCount.toPlainString());
            //设置subids
            String list_sub_ids = list_order_items.stream().map(item -> item.getId() + "").collect(Collectors.joining(","));
            orderItem.setSubids(list_sub_ids);
            //门店数量
            long count_md = list_order_items.stream().map(OrderItem::getMdId).distinct().count();
            orderItem.setMdCount(count_md + "");
        }
        //获取仓库信息
        int enterPriseId = LansTools.getEnterPriseId();
        //获取配送中心
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);
        list_result.forEach(item -> {
            InventoryItems inventoryItems = inventoryItemsService.getByGoodsId2(item.getGoodsId(), dept_pszx.getId());
            if (inventoryItems != null) {
                Inventory inventory = inventoryService.getById(inventoryItems.getInventoryId());
                inventoryItems.setInventoryName(inventory.getInventoryName());
                item.setInventoryId(inventory.getId());

            } else {
                inventoryItems = new InventoryItems();
                inventoryItems.setDeptId(dept_pszx.getId());
                inventoryItems.setCount("0");
                inventoryItems.setGoodsId(Long.valueOf(item.getGoodsId()));
                inventoryItems.setEnterpriseId(enterPriseId);
            }
            item.setInventoryItems(inventoryItems);


            //补货量计算
            double dex_buhuo = new BigDecimal(inventoryItems.getCount()).subtract(new BigDecimal(item.getOrderCount())).doubleValue();
            if (dex_buhuo < 0) {
                item.setBuhuoCount(Math.abs(dex_buhuo) + "");
            }

        });
        list_result.sort(Comparator.comparing(OrderItem::getInventoryId));
        return Result.success(list_result);
    }


    @PostMapping("/getSuggestSupplierCangPei")
    public Result getSuggestSupplierCangPei(@RequestBody List<OrderItem> list){
        list.forEach(item ->{
            List<SupplierGoods> list_supplier_goods = supplierGoodsService.listZbSupplierByGoodsId2(item.getGoodsId());
            BuhuoPojo pojo =  new BuhuoPojo();
            pojo.setInventoryId(item.getInventoryItems().getInventoryId());
            pojo.setBuhuoCount(item.getBuhuoCount());
            pojo.setGoodsId(item.getGoodsId());
            if (!list_supplier_goods.isEmpty()){
               SupplierGoods  supplierGoods = list_supplier_goods.get(0);
                //获取供应商名称
                Supplier supplier = supplierService.getById(supplierGoods.getSupplierid());
                if (supplier != null){
                    pojo.setSupplierId(supplier.getId());
                    pojo.setGoodsPrice(supplierGoods.getGoodsPrice());
                }
            }
            item.setBuhuoPojo(pojo);

        });

        return  Result.success(list);
    }
//    @GetMapping("/getExterPurchaseCollectItem")
//    public Result getExterPurchaseCollectItem(String plainTime,boolean dailyXj) {
//        List<OrderItem> list_result = new ArrayList<>();
//        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());
//        LambdaQueryWrapper<OrderItem> eq = new LambdaQueryWrapper<OrderItem>()
//                .eq(OrderItem::getSupplierId, supplier_pszx.getId())
//                .like(OrderItem::getPlainTime, plainTime)
//                .eq(OrderItem::getOrderType, OrderType.SG)
//                .eq(OrderItem::getGoodsSource, GoodsSourceType.EXTERPURCHASE) //需要是外采的
//                .eq(OrderItem::isDailyXj, dailyXj)//需要询价的---和合同供应商
//                .orderByDesc(OrderItem::getId);
//
//        List<OrderItem> list = orderItemService.list(eq);
//
//        Map<Integer, List<OrderItem>> map_goodsId_list = list.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));
//
//        for (List<OrderItem> list_order_items : map_goodsId_list.values()) {
//            //统一设置
//            OrderItem orderItem = list_order_items.get(0);
//            list_result.add(orderItem);
//            //订货数量
//            BigDecimal orderItemsCount_with_ratio = OrderItemUtils.getItemsOrderCountWithRatio(list_order_items);
//            BigDecimal orderItemsCount_without_ratio = OrderItemUtils.getItemsOrderCountWithoutRaito(list_order_items);
//            orderItem.setOrderCount(orderItemsCount_without_ratio.toPlainString());
//            orderItem.setOrderCountWithRaio(orderItemsCount_with_ratio.toPlainString());
//            //设置subids
//            String list_sub_ids = list_order_items.stream().map(item -> item.getId() + "").collect(Collectors.joining(","));
//            orderItem.setSubids(list_sub_ids);
//            //门店数量
//            long count_md = list_order_items.stream().map(OrderItem::getMdId).distinct().count();
//            orderItem.setMdCount(count_md + "");
//        }
//        list_result.forEach(item -> {
//            Supplier supplier_zb = supplierService.getById(item.getSupplierId2());
//            if (supplier_zb != null) {
//                item.setSupplierName2(supplier_zb.getSupplierName());
//            }
//        });
//        list_result.sort(Comparator.comparing(OrderItem::getSupplierId2));
//        return Result.success(list_result);
//    }

    @PostMapping("/changeSupplier")
    @Transactional
    public Result changeSupplier(@RequestBody OrderItem orderItem) {
        //1.查找清单中是否有这个配置
        SupplierGoods supplierGoods = supplierGoodsService.getOneOpt(new LambdaQueryWrapper<SupplierGoods>().eq(SupplierGoods::getGoodsid, orderItem.getGoodsId()).eq(SupplierGoods::getSupplierid, orderItem.getSupplierId2())).orElse(null);

        //2.有的话,返回价格;没有的话就新增
        String goodsPrice2 = null;
        if (supplierGoods != null) {
            goodsPrice2 = supplierGoods.getGoodsPrice();
        } else {
            //如果为null----那么清单中新增
            supplierGoods = new SupplierGoods();
            supplierGoods.setGoodsid(orderItem.getGoodsId());
            supplierGoods.setSupplierid(orderItem.getSupplierId2());
            supplierGoodsService.save(supplierGoods);
        }
        //3.将这个货品从其他供应商的清单中清除掉
        List<SupplierGoods> list_zb_gys = supplierGoodsService.listZbSupplierByGoodsId(orderItem.getEnterpriseId(), orderItem.getSupplierId2());
        List<SupplierGoods> list_zb_gys_delete = list_zb_gys.stream().filter(sg -> sg.getSupplierid() != orderItem.getSupplierId2()).toList();
        supplierGoodsService.removeBatchByIds(list_zb_gys_delete);


        //4.更改详单中的价格和供应商
        List<Integer> list_orderitem_ids = Arrays.stream(orderItem.getSubids().split(",")).distinct().map(Integer::parseInt).collect(Collectors.toList()); //去重后的供应商
        boolean update = orderItemService.update(new LambdaUpdateWrapper<OrderItem>()
                .set(OrderItem::getSupplierId2, orderItem.getSupplierId2())
                .set(OrderItem::getGoodsPrice2, goodsPrice2)
                .in(OrderItem::getId, list_orderitem_ids));
        return Result.success(goodsPrice2);

    }

    @PostMapping("/updatePrice")
    @Transactional
    public Result updatePrice(@RequestBody OrderItem orderItem) {
        //1.更改清单中价格
        SupplierGoods supplierGoods = supplierGoodsService.getOneOpt(new LambdaQueryWrapper<SupplierGoods>().eq(SupplierGoods::getGoodsid, orderItem.getGoodsId()).eq(SupplierGoods::getSupplierid, orderItem.getSupplierId2())).orElse(null);
        if (supplierGoods != null) {
            supplierGoods.setGoodsPrice(orderItem.getGoodsPrice2());
            supplierGoodsService.updateById(supplierGoods);
        }
        //2.更改详单中价格
        List<Integer> list_orderitem_ids = Arrays.stream(orderItem.getSubids().split(",")).distinct().map(Integer::parseInt).collect(Collectors.toList()); //去重后的供应商
        boolean update = orderItemService.update(new LambdaUpdateWrapper<OrderItem>()
                .set(OrderItem::getSupplierId2, orderItem.getSupplierId2())
                .set(OrderItem::getGoodsPrice2, orderItem.getGoodsPrice2())
                .in(OrderItem::getId, list_orderitem_ids));
        return Result.success();
    }

    @GetMapping("/getCollectItem")
    public Result getCollectItem(String plainTime, int goodsId) {
        List<OrderItem> list_result = new ArrayList<>();
        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());
        LambdaQueryWrapper<OrderItem> eq = new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getSupplierId, supplier_pszx.getId())
                .like(OrderItem::getPlainTime, plainTime)
                .eq(OrderItem::getGoodsId, goodsId)
                //已关单的或者配送中心日采的
                .and(wrapper->wrapper.ne(OrderItem::getState,OrderItemState.INIT).or().gt(OrderItem::getSupplierId2,0))
                .eq(OrderItem::getOrderType, OrderType.SG)
                .orderByDesc(OrderItem::getId);
        List<OrderItem> list = orderItemService.list(eq);
        //门店数
        long mdCount = list.stream().map(OrderItem::getMdId).count();

        //这里会有档口的单据--所以需要合并一下
        Map<Integer, List<OrderItem>> map_mdId_list = list.stream().collect(Collectors.groupingBy(OrderItem::getMdId));
        for (List<OrderItem> list_md_items : map_mdId_list.values()) {
            OrderItem orderItem = list_md_items.get(0);
            orderItem.setMdCount(mdCount + "");
            //总的订货量
            BigDecimal orderItemsCount = OrderItemUtils.getItemsOrderCountWithRatio(list_md_items);
            orderItem.setOrderCount(orderItemsCount.toPlainString());
            //门店名称
            Dept dept = deptService.getById(orderItem.getMdId());
            orderItem.setMdName(dept.getDeptName());
            orderItem.setMdLinkman(dept.getManager());
            orderItem.setMdLinMobile(dept.getPhone());
            //供应商
            Supplier supplier_zb = supplierService.getById(orderItem.getSupplierId2());
            if (supplier_zb != null) {
                orderItem.setSupplierName(supplier_zb.getSupplierName());
            }

            list_result.add(orderItem);
        }

        return Result.success(list_result);
    }
}

























