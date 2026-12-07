package com.lans.scm.controller.mobile.xcx.xj;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.SupplierType;
import com.lans.scm.common.XyOrderState;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/xcx/xy")
public class XyController {
    @Autowired
    XyOrderService xyOrderService;
    @Autowired
    XyItemService xyItemService;
    @Autowired
    XyItemDetailService xyItemDetailService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    DeptService deptService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    UserService userService;
    @Autowired
    OrderItemService orderitemservice;
//
//    @GetMapping("/list_cg")
//    public Result list_cg(int cgId, int orderState) {
//        //1.获取现在时间
//        String currTime = DateUtils.get_hms2();
//
//        QueryWrapper<XyItem> queryWrapper_item = new QueryWrapper<XyItem>().eq("cgId", cgId);
//        if (orderState == XyOrderState.INIT) { //未发布
//            queryWrapper_item.ge("quoteStartTime", currTime);
//        } else if (orderState == XyOrderState.QUOTERECEIVED) {//询价中
//            queryWrapper_item.le("quoteStartTime", currTime)
//                    .ge("quoteEndTime", currTime).isNull("bidDate");
//        } else if (orderState == XyOrderState.QUOTEEND) {//报价截止---评标
//            queryWrapper_item.le("quoteEndTime", currTime)
//                    .ge("publicTime", currTime).isNull("bidDate");
//
//        } else if (orderState == XyOrderState.PUBLISHED) {//已公布----授标---从item中可以获取到
//            queryWrapper_item.le("publicTime", currTime).or().isNotNull("bidDate");
//        }
//
//        //2.从详单中获取对应的订单
//        List<XyItem> list_items = xyItemService.list(queryWrapper_item);
//        if (list_items.isEmpty()) { //如果没有直接返回----要不in会出错
//            return Result.success(new ArrayList<XyOrder>());//需要返回一个空的数组,要不小程序端会出错
//        }
//        //3.查询他对应的order
//        List<Long> list_orderIds = list_items.stream().map(XyItem::getOrderId).distinct().toList();
//        //4.查询对应的订单实体类
//        List<XyOrder> list = xyOrderService.list(new QueryWrapper<XyOrder>().in("id", list_orderIds).orderByDesc("id").last("limit 8"));
//        list.forEach(order -> {
//            //5.数量需要重新计算
//            long count_items = xyItemService.count(new QueryWrapper<XyItem>().eq("orderId", order.getId()).eq("cgId", cgId));
//            order.setCount((int) count_items);
//            //6.计算报价进度
//            List<XyItemDetail> list_details = xyItemDetailService.list(new QueryWrapper<XyItemDetail>().eq("orderId", order.getId()).eq("cgId", cgId));
//            long count_quote = list_details.stream().map(XyItemDetail::getItemId).distinct().count();
//            order.setCount_quote(count_quote);
//        });
//        return Result.success(list);
//    }
//
//
//    @GetMapping("/findById_cg")
//    public Result findById_cg(int orderId, int cgId) {
//        XyOrder xyOrder = xyOrderService.getById(orderId);
//        List<XyItem> list_items = xyItemService.list(new QueryWrapper<XyItem>()
//                .eq("orderId", orderId).eq("cgId", cgId));
//        xyOrder.setList_items(list_items);
//        return Result.success(xyOrder);
//    }
//
//    /**
//     * 携带上供应商的报价
//     */
//    @GetMapping("/findById_detail_cg")
//    public Result findById_detail_cg(int orderId, int cgId) {
//        XyOrder xyOrder = xyOrderService.getById(orderId);
//        //1.获取自己的详单
//        List<XyItem> list_items = xyItemService.list(new QueryWrapper<XyItem>().eq("orderId", orderId).eq("cgId", cgId));
//        for (XyItem item : list_items) {
//            List<XyItemDetail> list = xyItemDetailService.list(new QueryWrapper<XyItemDetail>().eq("cgId", cgId).eq("itemId", item.getId()));
//            if (!StrUtil.isEmptyIfStr(item.getSupplierIds())) { //有可能还没绑定供应商就进入到这里
//                //2.查看谁没有报价
//                List<Integer> list_quote_supplierIds = list.stream().map(XyItemDetail::getSupplierId).toList();
//                List<Integer> list_item_supplierIds = Arrays.stream(item.getSupplierIds().split(",")).map(Integer::parseInt).toList();
//                list_item_supplierIds.forEach(supplierId -> {
//                    if (!list_quote_supplierIds.contains(supplierId)) { //没有报价
//                        Supplier supplier = supplierService.getById(supplierId);
//                        //虚拟构建他的实体类
//                        XyItemDetail bean = new XyItemDetail();
//                        bean.setItemId(item.getId());
//                        bean.setSupplierId(supplierId);
//                        bean.setCgId(item.getCgId());
//                        bean.setGoodsId(item.getGoodsId());
//                        bean.setOrderId(item.getOrderId());
//                        bean.setGoodsPrice(99999D);
//                        bean.setSupplierName(supplier.getSupplierName());
//                        list.add(bean);
//                    }
//                });
//            }
//            //3.设置他的所有报价
//            //进行一个排序---依据价格--从低到高----没有报价的放到最后
//            list.sort(Comparator.comparing(XyItemDetail::getGoodsPrice));
//            item.setList_items(list);
//        }
//        ;
//        xyOrder.setList_items(list_items);
//        //重新设置数量
//        xyOrder.setCount(list_items.size());
//        return Result.success(xyOrder);
//    }
//
//
//    @GetMapping("/findById_detail_cg_sync")
//    public Result findById_detail_cg_sync(int orderId, int cgId) {
//
//        XyAsyncPojo info = new XyAsyncPojo();
//
//        //1.先将item找出来
//        List<XyItem> list_items = xyItemService.list(new QueryWrapper<XyItem>().eq("orderId", orderId).eq("cgId", cgId));
//
//        //2.将没有报价的筛选出来
//        List<XyItem> list_quote_no = list_items.stream().filter(item -> item.getSupplierId() == null).toList();
//
//        //3.将有供应商的进行分析
//        list_items.removeAll(list_quote_no);
//
//
//        //4.按照供应商进行分组
//        Map<Integer, List<XyItem>> map_supplierId_list_items = list_items.stream().collect(Collectors.groupingBy(XyItem::getSupplierId));
//        map_supplierId_list_items.forEach((supplierId, list_supplier_items) -> {
//
//            //4.给item设置中选的条目
////          Supplier supplier = supplierService.getById(supplierId);
//            XyAsyncItemPojo itemPojo = new XyAsyncItemPojo();
//            XyItem item_random = list_supplier_items.get(0); //为了获取供应商名称
//            itemPojo.setSupplierName(item_random.getSupplierName());
//            itemPojo.setSupplierId(supplierId);
//            itemPojo.getList_items().addAll(list_supplier_items);
//            //5.给每个选定的商品的价格做排名
//            list_supplier_items.forEach(supplier_item -> {
//                //计算他的排名----获取所有报价
//                List<XyItemDetail> list_details = xyItemDetailService.list(new QueryWrapper<XyItemDetail>().eq("itemId", supplier_item.getId()).orderByAsc("goodsPrice"));
//                //查看supplier_item的id,在list_details中排第几个
//                List<Integer> list_details_supplierId = list_details.stream().map(XyItemDetail::getSupplierId).toList();
//                int rank = list_details_supplierId.indexOf(supplier_item.getSupplierId());
//                supplier_item.setRank(rank);
//            });
//            //5.给item设置其他的条目
//            //a.已经入选的itemId
//            List<Long> list_quote_optimal_itemIds = list_supplier_items.stream().map(XyItem::getId).toList();
//            //b.此供应商应当报价的所有item---应当在此采购下
//            List<XyItem> list_supplier_all_items = xyItemService.list(new QueryWrapper<XyItem>().eq("orderId", orderId).eq("cgId", cgId).like("supplierIds", supplierId));
//            List<Long> list_quote_all_itemIds = list_supplier_all_items.stream().map(XyItem::getId).collect(Collectors.toList());
//            //c.选出没有入选的item
//            list_quote_all_itemIds.removeAll(list_quote_optimal_itemIds);
//            list_quote_all_itemIds.forEach(itemId -> {
//                XyItem item = xyItemService.getById(itemId);
//                XyItemDetail itemDetail = xyItemDetailService.getOneOpt(new QueryWrapper<XyItemDetail>().eq("itemId", itemId).eq("supplierId", supplierId)).orElse(null);
//                if (itemDetail == null) {
//                    itemDetail = new XyItemDetail();
//                    itemDetail.setGoodsPrice(null);
//                }
//                itemDetail.setOrderId(item.getOrderId());
//                itemDetail.setItemId(itemId);
//                itemDetail.setSupplierId(supplierId);
//                itemDetail.setGoodsId(item.getGoodsId());
//                itemDetail.setGoodsName(item.getGoodsName());
//                itemDetail.setGoodsSpec(item.getGoodsSpec());
//                itemDetail.setGoodsUnit(item.getGoodsUnit());
//                itemDetail.setOrderCount(item.getOrderCount());
//                itemPojo.getList_other_details().add(itemDetail);
//
//                //对他的报价--进行排名
//                if (itemDetail.getId() != null) { //说明报价了----进行排名
//                    //计算他的排名----获取所有报价
//                    List<XyItemDetail> list_details = xyItemDetailService.list(new QueryWrapper<XyItemDetail>().eq("itemId", itemDetail.getItemId()).orderByAsc("goodsPrice"));
//                    //查看supplier_item的id,在list_details中排第几个
//                    List<Integer> list_details_supplierId = list_details.stream().map(XyItemDetail::getSupplierId).toList();
//                    int rank = list_details_supplierId.indexOf(itemDetail.getSupplierId());
//                    itemDetail.setRank(rank);
//                }
//
//            });
//            info.getList_items().add(itemPojo);
//        });
//        //5.计算整单的----------最低单价金额,订单金额,最高单价金额,订单金额
//        BigDecimal money_min_price = new BigDecimal(0);
//        BigDecimal money_min_order = new BigDecimal(0);
//        BigDecimal money_max_price = new BigDecimal(0);
//        BigDecimal money_max_order = new BigDecimal(0);
//        for (XyItem item : list_items) {
//            //计算每一个的最低金额
//            List<XyItemDetail> list_details = xyItemDetailService.list(new QueryWrapper<XyItemDetail>().eq("itemId", item.getId()).orderByAsc("goodsPrice"));
//            if (!list_details.isEmpty()) {
//                XyItemDetail detail_min = list_details.get(0);
//                XyItemDetail detail_max = list_details.get(list_details.size() - 1);
//                money_min_price = money_min_price.add(new BigDecimal(detail_min.getGoodsPrice() + "")).setScale(1, RoundingMode.HALF_UP);
//                money_max_price = money_max_price.add(new BigDecimal(detail_max.getGoodsPrice() + "")).setScale(1, RoundingMode.HALF_UP);
//                money_min_order = money_min_order.add(new BigDecimal(item.getOrderCount()).multiply(new BigDecimal(detail_min.getGoodsPrice() + ""))).setScale(1, RoundingMode.HALF_UP);
//                money_max_order = money_max_order.add(new BigDecimal(item.getOrderCount()).multiply(new BigDecimal(detail_max.getGoodsPrice() + ""))).setScale(1, RoundingMode.HALF_UP);
//
//            }
//        }
//        //6.计算当前的单价金额和订单金额----以及各个供应商的----------单价金额,订单金额
//        BigDecimal money_curr_price = new BigDecimal(0);
//        BigDecimal money_curr_order = new BigDecimal(0);
//        for (XyAsyncItemPojo supplier_item : info.getList_items()) {
//            BigDecimal money_supplier_price = new BigDecimal(0);
//            BigDecimal money_supplier_order = new BigDecimal(0);
//            for (XyItem item : supplier_item.getList_items()) {
//                if (item.getGoodsPrice() == null) {
//                    continue;
//                }
//                money_supplier_price = money_supplier_price.add(new BigDecimal(item.getGoodsPrice())).setScale(1, RoundingMode.HALF_UP);
//                money_supplier_order = money_supplier_order.add(new BigDecimal(item.getOrderCount()).multiply(new BigDecimal(item.getGoodsPrice()))).setScale(1, RoundingMode.HALF_UP);
//            }
//            supplier_item.setMoney_price(money_supplier_price.toPlainString());
//            supplier_item.setMoney_order(money_supplier_order.toPlainString());
//
//            //计算单据的当前金额
//            money_curr_price = money_curr_price.add(money_supplier_price);
//            money_curr_order = money_curr_order.add(money_supplier_order);
//        }
//        //7.设置整单的金额
//        info.setMoney_min_price(money_min_price.toPlainString());
//        info.setMoney_min_order(money_min_order.toPlainString());
//
//        info.setMoney_max_price(money_max_price.toPlainString());
//        info.setMoney_max_order(money_max_order.toPlainString());
//
//        info.setMoney_curr_price(money_curr_price.toPlainString());
//        info.setMoney_curr_order(money_curr_order.toPlainString());
//
//
//        //8.将未报价的手动添加
//        XyAsyncItemPojo itemPojo_no_supplier = new XyAsyncItemPojo();
//        itemPojo_no_supplier.setSupplierName("未报价");
//        itemPojo_no_supplier.getList_items().addAll(list_quote_no);
//        info.getList_items().add(itemPojo_no_supplier);
//
//
//        //9.获取未入选的供应商---一个商品也没有入选的供应商
//        //a.将这个单子中涉及到的供应商都选出来---重新查一遍,上述查的单子有removeAll
//        List<XyItem> list_items_all = xyItemService.list(new QueryWrapper<XyItem>().eq("orderId", orderId).eq("cgId", cgId));
//        String all_supplierIds = list_items_all.stream().map(XyItem::getSupplierIds).collect(Collectors.joining(","));
//        List<Integer> list_all_supplierIds = Arrays.stream(all_supplierIds.split(",")).distinct().map(Integer::parseInt).collect(Collectors.toList()); //去重后的供应商
//        //b.获取入选的供应商id
//        List<Integer> list_optimal_supplierIds = info.getList_items().stream().map(XyAsyncItemPojo::getSupplierId).toList();
//        //c.获取到未入选的供应商id
//        boolean b = list_all_supplierIds.removeAll(list_optimal_supplierIds);
//        list_all_supplierIds.forEach(supplierId_no -> {
//            Supplier supplier = supplierService.getById(supplierId_no);
//            XyAsyncItemPojo itemPojo = new XyAsyncItemPojo();
//            itemPojo.setSupplierName(supplier.getSupplierName());
//            info.getList_other_items().add(itemPojo);
//        });
//
//        return Result.success(info);
//    }
//
//    @PostMapping("/bindSuppliers")
//    public Result bindSuppliers(@RequestBody XyOrder xyOrder) {
//        boolean b = xyItemService.updateBatchById(xyOrder.getList_items());
//        return Result.success();
//    }
//
//
//    @GetMapping("/list_supplier")
//    public Result list_supplier(int supplierId, int orderState) {
//        //1.获取现在时间
//        String currTime = DateUtils.get_hms2();
//        //2.只能获取询价中---授标
//        QueryWrapper<XyItem> queryWrapper_item = new QueryWrapper<XyItem>().like("supplierIds", supplierId);
//        if (orderState == XyOrderState.QUOTERECEIVED) {//询价中
//            queryWrapper_item.le("quoteStartTime", currTime)
//                    .ge("quoteEndTime", currTime).isNull("bidDate");
//        } else if (orderState == XyOrderState.PUBLISHED) {//已公布----授标---从item中可以获取到
//            queryWrapper_item.le("publicTime", currTime).or().isNotNull("bidDate");
//        }
//        //2.从详单中获取对应的订单
//        List<XyItem> list_items = xyItemService.list(queryWrapper_item);
//        if (list_items.isEmpty()) { //如果没有直接返回----要不in会出错
//            return Result.success(new ArrayList<XyOrder>());//需要返回一个空的数组,要不小程序端会出错
//        }
//
//        //3.查询他对应的order
//        List<Long> list_orderIds = list_items.stream().map(XyItem::getOrderId).distinct().toList();
//        //4.查询对应的订单实体类
//        List<XyOrder> list = xyOrderService.list(new QueryWrapper<XyOrder>().in("id", list_orderIds).orderByDesc("id").last("limit 8"));
//
//        list.forEach(order -> {
//            //4.数量需要重新计算
//            long count = xyItemService.count(new QueryWrapper<XyItem>().eq("orderId", order.getId()).like("supplierIds", supplierId));
//            order.setCount((int) count);
//            //5.设置报价进度
//            long quoteCount = xyItemDetailService.count(new QueryWrapper<XyItemDetail>().eq("supplierId", supplierId).eq("orderId", order.getId()));
//            order.setQuoteGoodsCount(quoteCount);
//        });
//        return Result.success(list);
//    }
//
//    @GetMapping("/findById_supplier")
//    public Result findById_supplier(int orderId, int supplierId) {
//        XyOrder xyOrder = xyOrderService.getById(orderId);
//        //1.设置数量
//        List<XyItem> list_items = xyItemService.list(new QueryWrapper<XyItem>().eq("orderId", orderId).like("supplierIds", supplierId));
//        xyOrder.setCount(list_items.size());
//        for (XyItem item : list_items) {
//            XyItemDetail xyItemDetail = xyItemDetailService.getOneOpt(new QueryWrapper<XyItemDetail>().eq("supplierId", supplierId).eq("itemId", item.getId())).orElse(null);
//            if (xyItemDetail != null) {
//                item.setTempSupplierGoodsPrice(xyItemDetail.getGoodsPrice());
//            } else {
//                item.setTempSupplierGoodsPrice(null);
//            }
//        }
//        xyOrder.setList_items(list_items);
//        return Result.success(xyOrder);
//    }
//
//    @GetMapping("/findByIdBid_supplier")
//    public Result findByIdBid_supplier(int orderId, int supplierId) {
//        XyOrder xyOrder = xyOrderService.getById(orderId);
//        //1.设置数量
//        List<XyItem> list_items = xyItemService.list(new QueryWrapper<XyItem>().eq("orderId", orderId).like("supplierIds", supplierId));
//        xyOrder.setCount(list_items.size());
//        xyOrder.setList_items(list_items);
//        return Result.success(xyOrder);
//    }
//
//    /**
//     * 配送中心的采购发布投标结果--更新的是总部供应商的供货清单
//     */
//    @GetMapping("/publishOrder_cg_pszx")
//    @Transactional
//    public Result publishOrder_cg_pszx(int orderId, int cgId) {
//
//        //1.获取企业id--更新发布日期
//        XyOrder xyOrder = xyOrderService.getById(orderId);
//        Date date_now = new Date();
//        xyOrder.setBidDate(date_now);
//        xyOrderService.updateById(xyOrder);
//
//        Integer enterpriseId = xyOrder.getEnterpriseId();
//        //2.获取配送中心
//        Supplier supplier_pszx = supplierService.getPszx(enterpriseId);
//        //3.获取配送中心机构
//        Dept dept_pszx = deptService.getByType(DeptType.PSZX, enterpriseId).get(0);
//        //4.获取配送中心的仓库
//        List<Inventory> list_inventories_pszx = inventoryService.list(new QueryWrapper<Inventory>().eq("deptId", dept_pszx.getId()));
//
//        List<XyItem> list_items = xyItemService.list(new QueryWrapper<XyItem>().eq("orderId", orderId).eq("cgId", cgId));
//        list_items.forEach(item -> {
//            //1.更新发布状态---设置一个发布时间即可
//            item.setBidDate(date_now);
//            xyItemService.updateById(item);
//            //2.更新总部供应商的供货清单---需要是总部的
//            if (item.getSupplierId() != null) {
//                //a.设置此货品在总部供应商中的默认供应商和价格
//                supplierGoodsService.changeZbDefaultSupplierGoods(item.getGoodsId(), item.getSupplierId(), item.getGoodsPrice());
//                //a.将所有涉及到这个商品的供应商先都删除
////                boolean b = supplierGoodsService.deleteByGoodsIdAndSupplierType(item.getGoodsId(), SupplierType.ZB);
////                //b.然后插入新的供应商关系--供应商是总部供应商
////                SupplierGoods supplierGoods = new SupplierGoods();
////                supplierGoods.setGoodsid(item.getGoodsId());
////                supplierGoods.setSupplierid(item.getSupplierId());
////                supplierGoods.setGoodsPrice(item.getGoodsPrice()); //这个是进价
////                supplierGoodsService.save(supplierGoods);
//                //c.查看配送中心的供货清单中是否有这个商品---没有的话,也添加到配送中心的供货清单中
////                if (!supplierGoodsService.isInPszxGoodsList(item.getGoodsId(), enterpriseId)) {
////                    SupplierGoods supplierGoods_pszx = new SupplierGoods();
////                    supplierGoods_pszx.setGoodsid(item.getGoodsId());
////                    supplierGoods_pszx.setSupplierid(supplier_pszx.getId());
////                    supplierGoods_pszx.setGoodsPrice(item.getGoodsPrice());//这个是售价--售价应当不确定呢吧
////                    supplierGoodsService.save(supplierGoods_pszx);
////                }
//                //d.查看仓库中是否有----仓库也需要进行校验绑定---配送中心的仓库中是否有此商品
////                if (!list_inventories_pszx.isEmpty()) {
////                    InventoryItems inventoryItems = inventoryItemsService.getByGoodsId2(item.getGoodsId(), dept_pszx.getId());
////                    if (inventoryItems == null) {
////                        inventoryItems = new InventoryItems();
////                        inventoryItems.setDeptId(dept_pszx.getId());
////                        inventoryItems.setGoodsId(Long.valueOf(item.getGoodsId()));
////                        inventoryItems.setSupplierId(supplier_pszx.getId());
////                        inventoryItems.setEnterpriseId(enterpriseId);
////                        inventoryItems.setInventoryId(list_inventories_pszx.get(0).getId()); //应当进入哪个仓库呢???---直接放到第一个仓库算了
////                        inventoryItemsService.save(inventoryItems);
////                    }
////                }
//
//
//                //3.已经下单的订单，需要更新对应的供应商信息---不需要更新---对门店来说都是下到配送中心的--不需要任何更新
//
//
//            }
//
//
//        });
//
//
//        return Result.success();
//    }
//
//
//    /**
//     * 小程序上创建询价单---一天只能有一个询价单
//     */
//    @PostMapping("/createXjOrder")
//    @Transactional(rollbackFor = Exception.class)
//    public Result createXjOrder(@RequestParam("uid") int uid, @RequestParam("plainTime") String plainTime, @RequestBody List<OrderItem> list_items) {
//
//        User user = userService.getById(uid);
//        //获取配送中心
////        Supplier supplier_pszx = supplierService.getPszx(user.getEnterpriseId());
//        //获取配送中心机构
//        Dept dept_pszx = deptService.getPszxDept(user.getEnterpriseId());
//
//        //1.一天只能有一个单子
//        List<XyOrder> list_local = xyOrderService.list(new LambdaQueryWrapper<XyOrder>()
////                .eq(XyOrder::getPlainTime, plainTime)
//                .eq(XyOrder::getDeptId, dept_pszx.getId()));
////                .eq(XyOrder::getType, 2)
//                //TODO: 2025-09-09 12:27  要是有下面条件---那么一天就会有多个询价单
////                .isNull(XyOrder::getBidDate) //必须是没有发布中标结果的---是否需要这个条件呢---一天只有一个单子
////                .eq(XyOrder::getPlainTime, plainTime));
//        XyOrder xyOrder = null;
//        if (!list_local.isEmpty()) {
//            xyOrder = list_local.get(0);
//        }
//        if (xyOrder == null) { //新增
//            //2.构建一个询价单
//            XyOrder order = new XyOrder();
//            LocalDateTime local_today = LocalDateTime.now();
//            String time_now = local_today.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
//            String titile = "日询价单" + time_now.split(" ")[0];
//
//            order.setTitle(titile);
//            order.setUpdateBy(user.getNickname());
//            order.setCreateTime(Date.from(local_today.atZone(ZoneId.systemDefault()).toInstant()));
//            LocalDateTime local_bidDate = local_today.plusDays(2);
//            order.setPublicTime(Date.from(local_bidDate.atZone(ZoneId.systemDefault()).toInstant()));
//            order.setQuoteStartTime(order.getCreateTime());
//            order.setQuoteEndTime(order.getPublicTime());
//            order.setLoseTime(order.getPublicTime());
//            order.setCount(list_items.size());
//            order.setUid(uid);
//            order.setEnterpriseId(user.getEnterpriseId());
//            order.setDeptId(dept_pszx.getId());
//            order.setCode("DXY" + DateUtils.get_hms());
////            order.setPublishType(2);
////            order.setType(2);//1:自定义询价  2:日询价
////            order.setPlainTime(plainTime);
//            xyOrderService.saveOrUpdate(order);
//
//            //3.详单使用
//            list_items.forEach(orderItem -> {
//                XyItem item = new XyItem();
//                item.setGoodsId(orderItem.getGoodsId());
//                item.setGoodsName(orderItem.getGoodsName());
//                item.setGoodsSpec(orderItem.getGoodsSpec());
//                item.setGoodsUnit(orderItem.getUnitWeight());
//                item.setOrderCount(orderItem.getOrderCount());
//                item.setOrderId(order.getId());
//                item.setCgId(orderItem.getCgId());
//                User user_cgy = userService.getById(orderItem.getCgId());
//                item.setCgUserName(user_cgy.getNickname());
//                String supplierIds = orderItem.getList_supplierIds().stream().map(supplierId -> supplierId + "").collect(Collectors.joining(","));
//                item.setSupplierIds(supplierIds);
////            item.setSupplierName("");
//                item.setQuoteStartTime(order.getQuoteStartTime());
//                item.setQuoteEndTime(order.getQuoteEndTime());
//                item.setPublicTime(order.getPublicTime());
//                item.setDhorderItemIds(orderItem.getSubids());
//                xyItemService.saveOrUpdate(item);
//
//            });
//        } else {//已经有了寻源单据了----那么就更新询价数量即可
//            List<XyItem> list_xy_items = xyItemService.list(new LambdaQueryWrapper<XyItem>().eq(XyItem::getOrderId, xyOrder.getId()));
//            for (OrderItem orderItem : list_items) {
//                //1.查看本地是否已有
//                XyItem xyitem = list_xy_items.stream().filter(xyItem -> xyItem.getGoodsId().equals(orderItem.getGoodsId())).findFirst().orElse(null);
//                if (xyitem != null) {//本地已有,进行更新
//                    String supplierIds = orderItem.getList_supplierIds().stream().map(supplierId -> supplierId + "").collect(Collectors.joining(","));
//
//                    xyItemService.update(new LambdaUpdateWrapper<XyItem>()
//                            .set(XyItem::getBidDate, null)
//                            .set(XyItem::getSupplierId, null)
//                            .set(XyItem::getSupplierName, null)
//                            .set(XyItem::getOrderCount, orderItem.getOrderCount()) //修改订货量
//                            .set(XyItem::getDhorderItemIds, orderItem.getSubids())//修改关联详单
//                            .set(XyItem::getCgId, orderItem.getCgId())//修改关联详单
//                            .set(XyItem::getSupplierIds, supplierIds)//修改关联详单
//                            .set(XyItem::getGoodsPrice, null)
//                            .set(XyItem::getPs, null)
//                            .set(XyItem::getGoodsPrice, null)
//                            .set(XyItem::getGoodsPrice, null)
//                            .eq(XyItem::getId, xyitem.getId()));
//                } else {//如果不存在---那么直接新增即可
//                    XyItem item = new XyItem();
//                    item.setGoodsId(orderItem.getGoodsId());
//                    item.setGoodsName(orderItem.getGoodsName());
//                    item.setGoodsSpec(orderItem.getGoodsSpec());
//                    item.setGoodsUnit(orderItem.getUnitWeight());
//                    item.setOrderCount(orderItem.getOrderCount());
//                    item.setOrderId(xyOrder.getId());
//                    item.setCgId(orderItem.getCgId());
//                    User user_cgy = userService.getById(orderItem.getCgId());
//                    item.setCgUserName(user_cgy.getNickname());
//                    String supplierIds = orderItem.getList_supplierIds().stream().map(supplierId -> supplierId + "").collect(Collectors.joining(","));
//                    item.setSupplierIds(supplierIds);
//                    //            item.setSupplierName("");
//                    item.setQuoteStartTime(xyOrder.getQuoteStartTime());
//                    item.setQuoteEndTime(xyOrder.getQuoteEndTime());
//                    item.setPublicTime(xyOrder.getPublicTime());
//                    item.setDhorderItemIds(orderItem.getSubids());
//                    xyItemService.saveOrUpdate(item);
//                }
//            }
//            ;
//            //只要存在---订单的状态一定要复位的
//            xyOrderService.update(new LambdaUpdateWrapper<XyOrder>()
////                    .set(xyOrder.getBidDate() != null, XyOrder::getBidDate,null)
//                    .set(XyOrder::getBidDate, null)
//                    .eq(XyOrder::getId, xyOrder.getId()));
//        }
//
//
//        return Result.success();
//    }
//
//    /**
//     * 询价结束后---绑定供应商
//     */
//    @PostMapping("/changeSupplierByXj")
//    public Result changeSupplierByXj(@RequestBody List<OrderItem> list_items) {
//        list_items.forEach(item -> {
//            if (!StrUtil.isEmptyIfStr(item.getSubids())) { //这里是合并的
//                orderitemservice.update(new LambdaUpdateWrapper<OrderItem>()
//                        .set(OrderItem::getSupplierId2, item.getXyItem().getSupplierId())
//                        .set(OrderItem::getGoodsPrice2, item.getXyItem().getGoodsPrice())
//                        .inSql(OrderItem::getId, item.getSubids()));
//            }
//        });
//
//        return Result.success();
//    }
}


















