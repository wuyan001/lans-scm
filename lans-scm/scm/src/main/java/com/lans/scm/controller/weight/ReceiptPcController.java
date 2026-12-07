package com.lans.scm.controller.weight;

import cn.hutool.core.lang.Pair;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.*;
import com.lans.scm.mapper.OrderItemMapper;
import com.lans.scm.mapper.OrderMapper;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/receipt")
public class ReceiptPcController {
    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    DeptService deptService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    OrderMapper orderMapper;
    @Autowired
    OrderItemMapper orderItemMapper;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    private InventoryService inventoryService;

    //TODO: 2025-10-01 12:56 巧湘子使用
    @GetMapping("/page")
    public Result page(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                       @RequestParam(name = "pageSize", defaultValue = "10") Long pageSize,
                       @DateTimeFormat(pattern = "yyyy-MM-dd") String startTime,
                       @DateTimeFormat(pattern = "yyyy-MM-dd") String endTime,
                       @RequestParam(name = "shipped", required = false) Boolean shipped,
                       int orderType, String deptName, String orderCode, String supplierName) {


        //要使用倒序
        QueryWrapper<Order> queryWrapper = new QueryWrapper<Order>().eq("enterpriseId", LansTools.getEnterPriseId()).orderByDesc("id");
        if (ObjectUtil.isNotEmpty(startTime) && ObjectUtil.isNotEmpty(endTime)) {
            //格式化时间
            if (!startTime.contains(" ")) {
                startTime = startTime + " 00:00:00";
            }
            if (!endTime.contains(" ")) {
                endTime = endTime + " 23:59:59";
            }


            if (orderType == OrderType.RK) { //入库--使用的创建时间
                if (startTime.equals(endTime)) {
                    queryWrapper.like("createTime", startTime); //包含即可
                } else {
                    queryWrapper.ge("createTime", startTime);
                    queryWrapper.le("createTime", endTime);
                }
            } else { //其他的使用到货日期
                if (startTime.equals(endTime)) {
                    queryWrapper.like("plainTime", startTime); //包含即可
                } else {
                    queryWrapper.ge("plainTime", startTime);
                    queryWrapper.le("plainTime", endTime);
                }
            }
        }
        if (orderType != -1) {
            queryWrapper.eq("type", orderType);
        }
        if (shipped != null) {
            queryWrapper.eq("shipped", shipped);
        }
        if (StrUtil.isNotBlank(deptName)) {
            queryWrapper.like("deptName", deptName);
        }
        if (ObjectUtil.isNotEmpty(orderCode)) {
            queryWrapper.like("code", orderCode);
        }
        if (ObjUtil.isNotEmpty(supplierName)) {
            queryWrapper.like("supplierName", supplierName);
        }
        Page<Order> page = orderService.page(new Page<>(currentPage, pageSize), queryWrapper);

        page.getRecords().forEach(order -> {
            if (order.getMdId() > 0) {
                Dept dept_md = deptService.getById(order.getMdId());
                order.setMdName(dept_md == null ? "" : dept_md.getDeptName());
            }
        });
        //依照门店的id进行排序
        page.getRecords().sort((o1, o2) -> {
            if (o1.getMdId() > o2.getMdId()) {
                return 1;
            } else if (o1.getMdId() < o2.getMdId()) {
                return -1;
            } else {
                return 0;
            }
        });

        return Result.success(page);
    }

    @GetMapping("/getOrderById")
    public Result getOrderById(int orderId) {
        Order order = orderService.getById(orderId);
        Dept dept_md = deptService.getById(order.getMdId());
        order.setMdName(dept_md == null ? "" : dept_md.getDeptName());
        //需要收货人,联系方式,门店地址
        order.setLinkman(dept_md == null ? "" : dept_md.getManager());
        order.setLikmanmobile(dept_md == null ? "" : dept_md.getPhone());
        order.setAddress(dept_md == null ? "" : dept_md.getAddress());

        List<OrderItem> items = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", orderId));
        order.setList_items(items);
        return Result.success(order);
    }

    /**
     * 携带上了实时的库存量了
     */
    @GetMapping("/getOrderByIdWithStoreCount")
    public Result getOrderByIdWithStoreCount(int orderId) {
        Order order = orderService.getById(orderId);
        Dept dept_md = deptService.getById(order.getMdId());
        order.setMdName(dept_md == null ? "" : dept_md.getDeptName());
        //需要收货人,联系方式,门店地址
        order.setLinkman(dept_md == null ? "" : dept_md.getManager());
        order.setLikmanmobile(dept_md == null ? "" : dept_md.getPhone());
        order.setAddress(dept_md == null ? "" : dept_md.getAddress());
        List<OrderItem> items = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", orderId));

        //计算金额
        Pair<BigDecimal, BigDecimal> orderPairSum = OrderUtils.getOrderPairSum(items);
        order.setSum(orderPairSum.getKey().toPlainString());
        order.setActualSum(orderPairSum.getValue().toPlainString());


        order.setList_items(items);

        //如果没有完成出库,并且这个单子的供应商是配送中心--那么就获取配送中心的库存量
//        if (!order.isShipped()) {
        if (order.getOrderChukuId() == null) {
            //1.获取配送中心
            int enterPriseId = LansTools.getEnterPriseId();
            Dept dept_pszx = deptService.getByType(DeptType.PSZX, enterPriseId).get(0);
            Supplier supplier_pszx = supplierService.getPszx(enterPriseId);
            if (order.getSupplierId() == supplier_pszx.getId()) {
                for (OrderItem item : items) {
                    InventoryItems inventoryItems = inventoryItemsService.getByGoodsId2(item.getGoodsId(), dept_pszx.getId());
                    item.setInventoryItems(inventoryItems);
                    item.setStoreCount(inventoryItems == null ? "0" : inventoryItems.getCount());
                    //仓库id----进行排序
                    item.setInventoryId( inventoryItems == null ? 0 : inventoryItems.getInventoryId());
                }
            }

        }


        return Result.success(order);
    }


    /**
     * 携带上了实时的库存量了
     */
    @GetMapping("/getOrderByIdsWithStoreCount")
    public Result getOrderByIdsWithStoreCount(String orderIds) {
        //1.获取配送中心
        Dept dept_pszx = deptService.getPszxDept(LansTools.getEnterPriseId());
        List<Order> list_orders = orderService.list(new LambdaQueryWrapper<Order>().inSql(Order::getId, orderIds));
        Order order_first = list_orders.get(0);

        Dept dept_md = deptService.getById(order_first.getMdId());
        order_first.setMdName(dept_md == null ? "" : dept_md.getDeptName());
        //需要收货人,联系方式,门店地址
        order_first.setLinkman(dept_md == null ? "" : dept_md.getManager());
        order_first.setLikmanmobile(dept_md == null ? "" : dept_md.getPhone());
        order_first.setAddress(dept_md == null ? "" : dept_md.getAddress());
        List<OrderItem> list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>().inSql(OrderItem::getOrderId, orderIds));
        //需要进行合并
        List<OrderItem> list_items_hb = orderItemService.handler_hb_bygoodsid2(list_items);
        order_first.setList_items(list_items_hb);

        //需要获取仓库id
        for (OrderItem item : list_items_hb) {
            //获取他所在的仓库
            InventoryItems inventoryItem = inventoryItemsService.getByGoodsId2(item.getGoodsId(), dept_pszx.getId());
            if (inventoryItem != null){
                item.setInventoryId(inventoryItem.getInventoryId());
            }
        }



        return Result.success(order_first);
    }

    @PostMapping("/saveOrUpdate_pszx_rk")
    @Transactional(rollbackFor = Exception.class)
    public Result saveOrUpdate_pszx_rk(@RequestBody Order order) throws Exception {
        //1.获取配送中心
        int enterPriseId = LansTools.getEnterPriseId();
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, enterPriseId).get(0);

        //2.获取配送中心供应商
        Supplier supplier_pszx = supplierService.getPszx(enterPriseId);
        //3.获取他的供货清单
        List<SupplierGoods> list_pszx_goods = supplierGoodsService.list(new QueryWrapper<SupplierGoods>().eq("supplierid", supplier_pszx.getId()));
        List<Long> list_pszx_goodsIds = list_pszx_goods.stream().map(SupplierGoods::getGoodsid).toList();

        orderService.saveOrUpdate(order);
        for (OrderItem item : order.getList_items()) {
            item.setOrderId(order.getId());

            InventoryItems inventoryItems = inventoryItemsService.getByGoodsId2(item.getGoodsId(), dept_pszx.getId());

            //1.仓库清单处理
            if (inventoryItems == null) {
                inventoryItems = item.getInventoryItems();
                inventoryItems.setCount(item.getActualCount());
                //TODO: 2024-10-30 19:31 此处供应商id不正确，每个详单可能有不同的供应商id---保持不变用原来的
                inventoryItems.setSupplierId(order.getSupplierId()); //供应商
//                inventoryItems.setLastPrice(item.getActualPrice());
                //计算成本价格
                inventoryItems.setCostPrice(item.getActualPrice());

                inventoryItemsService.save(inventoryItems);
            } else {
                if (inventoryItems.getCount() == null) {
                    inventoryItems.setCount("0");
                }
                if (inventoryItems.getCostPrice() == null) {
                    inventoryItems.setCostPrice("0");
                }
                if (item.getActualPrice() == null ){
                    item.setActualPrice("0");
                }


                //计算成本价格与总数量
                Pair<BigDecimal,BigDecimal> pair_count_cost = inventoryItemsService.updateAddCostPrice(inventoryItems, item.getActualCount(), item.getActualPrice());
                BigDecimal total_count = pair_count_cost.getKey();
                BigDecimal cost_price = pair_count_cost.getValue();
//
//                //计算成本价格
//                BigDecimal local_sum = new BigDecimal(inventoryItems.getCostPrice()).multiply(new BigDecimal(inventoryItems.getCount())).setScale(1, RoundingMode.HALF_UP);
//                BigDecimal curr_item_sum = new BigDecimal(item.getActualPrice()).multiply(new BigDecimal(item.getActualCount())).setScale(1, RoundingMode.HALF_UP);
//                //总金额
//                BigDecimal sum = local_sum.add(curr_item_sum);
//                //总数量
//                BigDecimal total_count = new BigDecimal(inventoryItems.getCount()).add(new BigDecimal(item.getActualCount())).setScale(1, RoundingMode.DOWN);
//                //成本单价
//                String cost_price = sum.divide(total_count,1, RoundingMode.HALF_UP).toPlainString();

                inventoryItems.setCount(total_count.toPlainString()); //数量
                //TODO: 2024-10-30 19:31 此处供应商id不正确，每个详单可能有不同的供应商id---保持不变用原来的
                inventoryItems.setSupplierId(order.getSupplierId()); //供应商
//                inventoryItems.setLastPrice(item.getActualPrice());//最近价格
                inventoryItems.setCostPrice(cost_price.toPlainString());//成本价格
                //只有更新
                inventoryItemsService.updateById(inventoryItems);
            }

            //2.判断配送中心的供货清单中是否有此商品
            if (!list_pszx_goodsIds.contains(Long.valueOf(item.getGoodsId()))) {
                SupplierGoods supplierGoods = new SupplierGoods();
                supplierGoods.setGoodsid(item.getGoodsId());
                supplierGoods.setSupplierid(supplier_pszx.getId());
                supplierGoodsService.save(supplierGoods);
            }
            //TODO: 2024-10-30 19:34 3.判断当前供应商的供货清单中是否有此商品--前提是每个详单都有自己的供应商id
            //3.判断当前供应商的供货清单中是否有此商品
//            SupplierGoods supplierGoods = supplierGoodsService.getOne(new QueryWrapper<SupplierGoods>().eq("goodsid", item.getGoodsId()).eq("supplierid", order.getSupplierId()));

            //4.更新记录详单中的仓库名称与库存量
//            item.setInventoryName(inventoryItems.getInventoryName());
//            item.setTempStoreCount(inventoryItems.getCount());
//            item.setInventoryId(inventoryItems.getInventoryId());
//            item.setInventoryItemId(inventoryItems.getId());
//            orderItemService.saveOrUpdate(item);

        }
        return Result.success();

    }

    /**
     * 打印的时候---配送中心,完成库存的扣减
     */
    @PostMapping("/stockOut_pszx")
    @Transactional(rollbackFor = Exception.class)
    public Result stockOut_pszx(@RequestBody Order order) throws Exception {
//        if (!order.isShipped()) {
        if (order.getOrderChukuId() == null) {
            //1.进行打印状态更新
//            order.setShipped(true);
//            boolean b = orderService.updateById(order);
            //获取配送中心
            Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);
            //完成出库
            //3.对应的供应商是配送中心,那么仓库进行扣减----对应的供应商是普通供应商,普通供应现在还没有仓库管理
            List<OrderItem> list_items = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", order.getId()));
            for (OrderItem item : list_items) { //进行库存扣减
                //出库时,如果数量大于0,就进行比较,否则跳过
                if (Float.parseFloat(item.getPsCount()) == 0) {
                    continue;
                }
                InventoryItems inventoryItems = inventoryItemsService.getByGoodsId2(item.getGoodsId(), dept_pszx.getId());
                if (inventoryItems == null) {
                    throw new Exception(item.getGoodsName() + "不在仓库清单中");
                } else {
                    //进行扣减---允许负数
                    String remain_count = new BigDecimal(inventoryItems.getCount()).subtract(new BigDecimal(item.getPsCount())).toPlainString();
                    inventoryItems.setCount(remain_count);
                    //a.仓库更新
                    inventoryItemsService.updateById(inventoryItems);
//                    if (Float.parseFloat(remain_count) < 0) {
//                        throw new Exception(item.getGoodsName() + "库存量不足");
//                    } else {
//                        inventoryItems.setCount(remain_count);
//                        //a.仓库更新
//                        inventoryItemsService.updateById(inventoryItems);
//                    }
                }

            }

        }
        return Result.success();
    }


    @GetMapping("/delById_md")
    @Transactional
    public Result delById_md(int orderId) {
        Order order = orderService.getById(orderId);
        //1.找出子单据
        String subids = order.getSubids();
        if (!StrUtil.isEmptyIfStr(subids)) {
            //先删除子单据
            orderItemService.remove(new QueryWrapper<OrderItem>().inSql("orderId", subids));
            orderService.remove(new QueryWrapper<Order>().inSql("id", subids));
        }
        //4.删除自身验收单
        orderItemService.remove(new QueryWrapper<OrderItem>().eq("orderId", orderId));
        orderService.removeById(order.getId());
        return Result.success();
    }

    @GetMapping("/collectionOrders")
    @Transactional
    public Result collectionOrders(String orderIds) {
        //1.删除旧的单子,构建新的单子
        //2.将验收单(门店)删除----但是档口的单子,需要保留

        List<OrderItem> list_items_result = new ArrayList<>();

        //1.将orderItem都选出来
        List<OrderItem> list_items = orderItemService.list(new QueryWrapper<OrderItem>().inSql("orderId", orderIds));
        //2.判断这些单子中是否有相同的商品
        Map<Integer, List<OrderItem>> map_goodsId_list_items = list_items.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));
        map_goodsId_list_items.forEach((goodsId, list_goods_items) -> {
            OrderItem item_first = list_goods_items.get(0);
            //置为null,重新构建
            item_first.setId(null);
            item_first.setOrderId(null);

            StringBuilder sb_subids = new StringBuilder();
            BigDecimal bigDecimal_total_orderCount = new BigDecimal("0");
            for (OrderItem orderItem : list_goods_items) {
                if (sb_subids.isEmpty()) {
                    sb_subids = new StringBuilder(orderItem.getSubids());
                } else {
                    sb_subids.append(",").append(orderItem.getSubids());
                }
                bigDecimal_total_orderCount = bigDecimal_total_orderCount.add(new BigDecimal(orderItem.getOrderCount()));

            }
            item_first.setSubids(sb_subids.toString());
            item_first.setOrderCount(bigDecimal_total_orderCount.toPlainString());
            //TODO: 2024-12-30 9:16 这里不多---应当是合并实收量---而不是派送量
            item_first.setPsCount(bigDecimal_total_orderCount.toPlainString());
            list_items_result.add(item_first); //只要第一个

//            if (list_goods_items.size() > 1) {//相同商品进行合并
//                //将订单量--进行相加---然后将其他的都删除
//                BigDecimal bigDecimal_total_orderCount = new BigDecimal("0");
//                for (OrderItem item : list_goods_items) {
//                    bigDecimal_total_orderCount = bigDecimal_total_orderCount.add(new BigDecimal(item.getOrderCount()));
//                }
//                item_first.setOrderCount(bigDecimal_total_orderCount.toPlainString());
//                item_first.setPsCount(bigDecimal_total_orderCount.toPlainString());
//            }
        });


        //2.构建新的单子
        List<Order> list_orders = orderService.list(new QueryWrapper<Order>().inSql("id", orderIds));
        Order order_first = list_orders.get(0);
        String list_orderIds = list_orders.stream().map(order -> order.getId() + "").collect(Collectors.joining("-"));

        order_first.setCode("HYS" + DateUtils.get_hms() + "-" + list_orderIds);
        //需要整合subids
        StringBuilder order_subIds = new StringBuilder();
        for (Order order : list_orders) {
            if (order_subIds.isEmpty()) {
                order_subIds = new StringBuilder(order.getSubids());
            } else {
                order_subIds.append(",").append(order.getSubids());
            }
        }
        order_first.setId(null);
        order_first.setSubids(order_subIds.toString());
        order_first.setCount(list_items_result.size() + ""); //修改数量
//        String totalMoney = orderItemService.calTotalMoney(list_items_result);
//        order_first.setSum(totalMoney);
        orderService.save(order_first);
        list_items_result.forEach(item -> item.setOrderId(order_first.getId()));
        orderItemService.saveBatch(list_items_result);


        //2.将旧的单子详单都全部删除
        boolean remove = orderService.remove(new QueryWrapper<Order>().inSql("id", orderIds));
        boolean remove1 = orderItemService.remove(new QueryWrapper<OrderItem>().inSql("orderId", orderIds));
        return Result.success();

    }
}

















