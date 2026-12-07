package com.lans.scm.controller.mobile.xcx;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.*;
import com.lans.scm.common.SupplierType;
import com.lans.scm.json.mobile.OrderPojo;
import com.lans.scm.json.mobile.SupplierGoodsShopBean;
import com.lans.scm.service.*;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("xcx/match")
public class MatchSupplierController {
    @Autowired
    RoleService roleService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    UserService userService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    SupplierShopsService supplierShopsService;
    @Autowired
    OrderService orderService;
    @Autowired
    DeptService deptService;
    @Autowired
    SupplierGoodsMdService supplierGoodsMdService;

    /**
     * 获取详单，详单以上平类别的形式返回
     */
    @RequestMapping("/listOrderItemsByPlainTime")
//    public Result listOrderItemsByPlainTime(int uid, String plainTime, Long supplierId, boolean exterpurchase) {
    public Result listOrderItemsByPlainTime(int uid, String plainTime, Long supplierId) {
        User user = userService.getById(uid);
        List<OrderPojo> list = new ArrayList<>();
        if (roleService.isRoleByUid(uid, RoleTags.CSZ)) { //厨师长
            //1.获取配送中心
            Supplier supplier_pszx = supplierService.getPszx(user.getEnterpriseId());
            //1.获取门店指定日期的所有详单
            QueryWrapper<OrderItem> query = new QueryWrapper<OrderItem>()
                    .like("plainTime", plainTime)
                    .eq("orderType", OrderType.SG)
                    .eq("supplierId", supplierId)
                    .eq("state", OrderItemState.INIT) //已匹配的不显示
                    .eq("mdId", user.getDeptId());
//            if (exterpurchase) {
//                query.eq("goodsSource", GoodsSourceType.EXTERPURCHASE);
//            } else {
//                query.eq("goodsSource", GoodsSourceType.WAREHOUSE);
//            }
            List<OrderItem> list_md_date_items = orderItemService.list(query);
            //2.依据类别进行分类
            Map<String, List<OrderItem>> map_goodsType_items = list_md_date_items.stream().collect(Collectors.groupingBy(OrderItem::getGoodsType));
            map_goodsType_items.forEach((goodsType, list_goodstype_items) -> {
                //3.构建单据
                OrderPojo pojo = new OrderPojo();
                pojo.setGoodsTypeName(goodsType);
                //4.合单---门店的状态---生成电子秤时候，state是一起改变的--所以这里可以合并---因为状态都一样
                List<OrderItem> list_goodstype_items_hd = orderItemService.handler_hb_bygoodsid3(list_goodstype_items);
                //5.品类
                long count = list_goodstype_items_hd.stream().map(OrderItem::getGoodsId).distinct().count();
                pojo.setCount_orderitem(count + "");
                //6.金额
                pojo.setSum(orderItemService.calTotalMoney(list_goodstype_items_hd));
                //7.详单
                list_goodstype_items_hd.forEach(item -> {
                    Supplier supplier = supplierService.getById(item.getSupplierId());
                    if (supplier != null) {
                        item.setTemp_supplierName(supplier.getSupplierName());
                        //8.有供应商时,判断是否可替换供应商---是否是配送中心
                        if (supplier_pszx != null && supplier.getId().equals(supplier_pszx.getId())) {
                            item.setReplaceSupplier(false);
                        }
                    } else {
                        item.setTemp_supplierName("未知供应商");
                    }
                });
                pojo.setList_orderitems(list_goodstype_items_hd);
                list.add(pojo);
            });
            return Result.success(list);

        }

//        else if (roleService.isRoleByUid(uid, RoleTags.PSZX)) {//配送中心
//            //1.先获取订单---再通过订单获取详单
//            List<OrderItem> list_md_date_items = orderItemService.list(new QueryWrapper<OrderItem>()
//                    .like("plainTime", plainTime)
//                    .eq("orderType", OrderType.SG)
////                    .eq("orderType", OrderType.CG)
//                    //TODO: 2025-01-06 14:30 此处有点不妥，只要不是门店下的申购单，那么就是配送中心下的--这个逻辑有待改进
//                    .eq("mdId", 0)
//                    .eq("deptId", user.getDeptId())
//                    .eq("supplierId", supplierId)
//                    .eq("enterpriseId", user.getEnterpriseId()));
//
//            //2.依据类别进行分类
//            Map<String, List<OrderItem>> map_goodsType_items = list_md_date_items.stream().collect(Collectors.groupingBy(OrderItem::getGoodsType));
//            map_goodsType_items.forEach((goodsType, list_goodstype_items) -> {
//                //3.构建单据
//                OrderPojo pojo = new OrderPojo();
//                pojo.setGoodsTypeName(goodsType);
//                //4.合单---门店的状态---生成电子秤时候，state是一起改变的--所以这里可以合并---因为状态都一样
//                List<OrderItem> list_goodstype_items_hd = orderItemService.handler_hb_bygoodsid2(list_goodstype_items);
//                //5.品类
//                long count = list_goodstype_items_hd.stream().map(OrderItem::getGoodsId).distinct().count();
//                pojo.setCount_orderitem(count + "");
//                //6.金额
//                pojo.setSum(orderItemService.calTotalMoney(list_goodstype_items_hd));
//                //7.详单
//                list_goodstype_items_hd.forEach(item -> {
//                    Supplier supplier = supplierService.getById(item.getSupplierId());
//                    item.setTemp_supplierName(supplier != null ? supplier.getSupplierName() : "未知供应商");
//                });
//                pojo.setList_orderitems(list_goodstype_items_hd);
//                list.add(pojo);
//            });
//            return Result.success(list);
//        }
        return Result.error("没有权限进行匹配");

    }

    /**
     * 获取代送--并且是未处理的
     */
    @RequestMapping("/listOrderItemsByPlainTime_ps")
    public Result listOrderItemsByPlainTime_ps(int uid, String plainTime, boolean exterpurchase,
                                               boolean handler,
                                               boolean dailyXj,
                                               Long supplierId2) {
        User user = userService.getById(uid);
        //获取对应的supplierId
        Supplier supplier_pszx = supplierService.getById(user.getSupplierId());
        List<OrderPojo> list = new ArrayList<>();
        List<OrderItem> list_md_date_items = new ArrayList<>();

        if (exterpurchase) {
            if (handler) {//代送已处理的
                List<Order> list_exterpurchase_order_handler = orderService.list(new LambdaQueryWrapper<Order>()
                        .eq(Order::getType, OrderType.CGYS)
                        .like(Order::getPlainTime, plainTime)
                        .eq(Order::isDailyXj, dailyXj)//区分是否是询价的
                        .eq(Order::getSupplierId, supplier_pszx.getId())
                        .eq(Order::getSupplierId2, supplierId2));
//                        .apply("supplierId != supplierId2"));
                if (!list_exterpurchase_order_handler.isEmpty()) {
                    List<Long> list_order_ids = list_exterpurchase_order_handler.stream().map(Order::getId).toList();
                    list_md_date_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                            .in(OrderItem::getOrderId, list_order_ids));
                }
            } else { //代送未处理的
                list_md_date_items = orderItemService.list(new QueryWrapper<OrderItem>()
                        .eq("supplierId", supplier_pszx.getId())
                        .eq("supplierId2", supplierId2)
                        .eq("orderType", OrderType.SG)
                        .eq("state", OrderState.INIT) //只显示未处理的
                        .eq("dailyXj", dailyXj)//是否是需要每日询价的
                        .eq("goodsSource", GoodsSourceType.EXTERPURCHASE)//未处理的代送
                        .like("plainTime", plainTime)
                        .orderByDesc("id"));
            }
        } else {//直送的
            List<Order> list_zhisong_order = orderService.list(new LambdaQueryWrapper<Order>()
                    .eq(Order::getType, OrderType.CGYS)
                    .like(Order::getPlainTime, plainTime)
                    .eq(Order::getSupplierId, supplier_pszx.getId())
                    .apply("supplierId = supplierId2"));
            if (!list_zhisong_order.isEmpty()) {
                List<Long> list_order_ids = list_zhisong_order.stream().map(Order::getId).toList();
                list_md_date_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                        .in(OrderItem::getOrderId, list_order_ids));

            }
        }


        //2.依据类别进行分类
        Map<String, List<OrderItem>> map_goodsType_items = list_md_date_items.stream().collect(Collectors.groupingBy(OrderItem::getGoodsType));
        map_goodsType_items.forEach((goodsType, list_goodstype_items) -> {
            //3.构建单据
            OrderPojo pojo = new OrderPojo();
            pojo.setGoodsTypeName(goodsType);
            //4.合单---门店的状态---生成电子秤时候，state是一起改变的--所以这里可以合并---因为状态都一样
            List<OrderItem> list_goodstype_items_hd = orderItemService.handler_hb_bygoodsid2(list_goodstype_items);
            //5.品类
            long count = list_goodstype_items_hd.stream().map(OrderItem::getGoodsId).distinct().count();
            pojo.setCount_orderitem(count + "");
            //6.金额
            pojo.setSum(orderItemService.calTotalMoney(list_goodstype_items_hd));
            //7.详单
            list_goodstype_items_hd.forEach(item -> {
//                int supplierId = -1;
//                if (item.getgoodsSource() == goodsSource.DIRECT) {//直送
//                    supplierId = item.getSupplierId();
//                } else if (item.getgoodsSource() == goodsSource.FORWARD) { //代送
//                    supplierId = item.getSupplierId2();
//                }
                Supplier supplier = supplierService.getById(item.getSupplierId2());//直接就是代送
                item.setTemp_supplierName(supplier != null ? supplier.getSupplierName() : "未知供应商");
            });
            pojo.setList_orderitems(list_goodstype_items_hd);
            list.add(pojo);
        });
        return Result.success(list);
    }


    /**
     * 可以去掉了---现在还用着
     * 将可提供当前商品的供应商都列举出来
     * 使用了配送中心,配送中心中又将某些门店排除了
     */
    @RequestMapping("/listSupplierByGoodsId")
    public Result listSupplierByGoodsId(int uid, int goodsId) {
        User user = userService.getById(uid);
        List<SupplierGoodsShopBean> list_result = new ArrayList<>();
        SupplierGoodsShopBean supplierGoodsShopBean = null;
        if (roleService.isRoleByUid(uid, RoleTags.CSZ)) { //厨师长--匹配--是配送中心的,直接返回即可---是配送中心的商品
            Dept dept_md = deptService.queryMdByUid(uid);
            //判断是否是配送中心的商品
            Supplier supplier_pszx = supplierService.getPszx(user.getEnterpriseId());
            //查看是否是配送中心管理
            boolean isPszxGl = supplierGoodsService.isPszxGlExcludeMd(supplier_pszx.getId(), dept_md.getId(), goodsId);
            supplierGoodsShopBean = supplierGoodsService.getMdSupplierGoodsByGoodsIdSupplierId(isPszxGl, supplier_pszx.getId(), goodsId, dept_md.getId());

            if (supplierGoodsShopBean != null) {
                Supplier supplier = supplierService.getById(supplierGoodsShopBean.getSupplierid());
                if (!isPszxGl) {//不是配送中心的
                    //查询此供应商服务门店数
                    List<SupplierShops> list_supplier_shop = supplierShopsService.list(new LambdaQueryWrapper<SupplierShops>()
                            .eq(SupplierShops::getSupplierid, supplier.getId()));
                    long count_md = list_supplier_shop.stream().map(SupplierShops::getShopid).distinct().count();
                    supplier.setRelaShopCount(count_md);
                }
                supplierGoodsShopBean.setSupplier(supplier);
            }
        } else if (roleService.isRoleByUid(uid, RoleTags.PSZX)) {//配送中心---应当只用配送中心的供应商
            SupplierGoods supplierGoods = supplierGoodsService.getZbSupplierGoodsByGoodsIdSupplierId(uid, goodsId);
            if (supplierGoods != null) {
                supplierGoodsShopBean.setGoodsPrice(supplierGoods.getGoodsPrice());
                supplierGoodsShopBean.setGoodsid(goodsId);
                supplierGoodsShopBean.setSupplierid(supplierGoods.getSupplierid());
                //获取供应商
                Supplier supplier = supplierService.getById(supplierGoods.getSupplierid());
                supplierGoodsShopBean.setSupplier(supplier);
                //获取的是总部供应商--那么他是没有服务门店一说的
            }
        }
        if (supplierGoodsShopBean != null) {
            list_result.add(supplierGoodsShopBean);
        }
        return Result.success(list_result);
    }

    @RequestMapping("/listBySupplierNameDim")
    public Result listBySupplierNameDim(String suppliername_dim, long goodsId, int uid) {
        User user = userService.getById(uid);
        List<Supplier> list_suppliers = new ArrayList<>();
        //判断是否是配送中心的
        Supplier supplier_pszx = supplierService.getPszx(user.getEnterpriseId());
        if (roleService.isRoleByUid(uid, RoleTags.CSZ)) {
            //校验这个商品是否是配送中心的商品--或者配送中心清单中的货品
            //法2
            boolean isPszxGl = supplierGoodsService.isPszxGlExcludeMd(supplier_pszx.getId(), user.getMdId(), goodsId);
            if (isPszxGl) {
                Supplier pszx = supplierService.getPszx(user.getEnterpriseId());
                list_suppliers.add(pszx);
            } else {
                //即使配送中心不管---但是搜索到了,也应当添加进去
                if (supplier_pszx.getSupplierName().contains(suppliername_dim)) {
                    list_suppliers.add(supplier_pszx);
                }
                Dept dept_md = deptService.queryMdByUid(uid);
                //将本门店的供应商列出来---即使没有绑定商品--也应当列出来
                List<Supplier> list_md_suppliers = supplierService.listByMdId(dept_md.getId());
                for (Supplier item : list_md_suppliers) {
                    if (item.getSupplierName().contains(suppliername_dim)) { //模糊匹配
                        list_suppliers.add(item);
                    }
                }
            }
        } else if (roleService.isRoleByUid(uid, RoleTags.PSZX)) {
            list_suppliers = supplierService.list(new QueryWrapper<Supplier>()
                    .eq("enterpriseId", user.getEnterpriseId())
                    .eq("type", SupplierType.ZB)
                    .like("supplierName", suppliername_dim));
        }
        List<SupplierGoodsShopBean> list = new ArrayList<>();
        list_suppliers.forEach(supplier -> {
            SupplierGoodsShopBean bean = new SupplierGoodsShopBean();
            bean.setSupplierid(supplier.getId());
            bean.setGoodsid(goodsId);
            bean.setSupplier(supplier);
            //价格----获取价格
            SupplierGoods supplierGoods = supplierGoodsService.getOneOpt(new LambdaQueryWrapper<SupplierGoods>().eq(SupplierGoods::getGoodsid, goodsId).eq(SupplierGoods::getSupplierid, supplier.getId())).orElse(null);
            if (supplier.getType() == SupplierType.NORMAL) {//普通供应商
                //查询此供应商服务门店数
                List<SupplierShops> list_supplier_shop = supplierShopsService.list(new LambdaQueryWrapper<SupplierShops>().eq(SupplierShops::getSupplierid, supplier.getId()));
                long count_md = list_supplier_shop.stream().map(SupplierShops::getShopid).distinct().count();
                supplier.setRelaShopCount(count_md);
                //查询价格
                if (supplierGoods != null) {
                    bean.setGoodsPrice(supplierGoods.getGoodsPrice());
                }
            } else if (supplier.getType() == SupplierType.PSZX) {
                if (supplierGoods != null) {
                    //获取价格---是否有专门设置单独的价格
                    SupplierGoodsMd supplierGoodsMd = supplierGoodsMdService.getSupplierGoodsMd(supplierGoods.getId(), user.getMdId());
                    if (supplierGoodsMd != null) {
                        bean.setGoodsPrice(supplierGoodsMd.getGoodsPrice());
                    } else {
                        bean.setGoodsPrice(supplierGoods.getGoodsPrice());
                    }
                }
            } else if (supplier.getType() == SupplierType.ZB) {
                if (supplierGoods != null) {
                    bean.setGoodsPrice(supplierGoods.getGoodsPrice());
                }
            }

            list.add(bean);
        });
        return Result.success(list);

    }

    /**
     * 门店搜索供应商,配送中心搜索供应商----然后点击--->重新绑定供应商
     */
    @PostMapping("changeSupplier")
    @Transactional
    public Result changeSupplier(@RequestParam("uid") int uid, @RequestBody OrderItem orderItem) {
        //1.替换详单---这个详单是合并过的
        String[] subids = orderItem.getSubids().split(",");
        for (String subid : subids) {
            OrderItem item = orderItemService.getById(subid);
            item.setSupplierId(orderItem.getSupplierId());
            item.setSupplierId2(orderItem.getSupplierId());//---修改供应商
            item.setGoodsPrice(orderItem.getGoodsPrice());
            orderItemService.updateById(item);
        }
        if (roleService.isRoleByUid(uid, RoleTags.CSZ)) {
            List<SupplierGoodsShopBean> list_old_bind = supplierGoodsService.listMdGoodsShopSuppByGoodsIdMdId(orderItem.getGoodsId(), orderItem.getMdId());
            list_old_bind.forEach(item -> {
                if (item.getSupplierid() != orderItem.getSupplierId()) {//如果清单中有这个供应商了,那么就将其他的删除--他自己不要删除
                    supplierGoodsService.remove(new QueryWrapper<SupplierGoods>().eq("goodsid", item.getGoodsid()).eq("supplierId", item.getSupplierid()));
                }
            });


            //查看当前供应商清单中是否有这个货品----没有就添加---有的话就修改价格
            List<SupplierGoods> list_supplier_goods = supplierGoodsService.list(new QueryWrapper<SupplierGoods>().eq("goodsid", orderItem.getGoodsId()).eq("supplierid", orderItem.getSupplierId()));
            if (list_supplier_goods.isEmpty()) {
                //添加商品
                SupplierGoods supplierGoods = new SupplierGoods();
                supplierGoods.setGoodsid(orderItem.getGoodsId());
                supplierGoods.setGoodsPrice(orderItem.getGoodsPrice());
                supplierGoods.setSupplierid(orderItem.getSupplierId());
                supplierGoodsService.save(supplierGoods);
            } else {//如果存在，则修改价格
                SupplierGoods supplierGoods = list_supplier_goods.get(0);
                supplierGoods.setGoodsPrice(orderItem.getGoodsPrice());
                supplierGoodsService.updateById(supplierGoods);
            }
        } else if (roleService.isRoleByUid(uid, RoleTags.PSZX)) {
            //不需要删除了---只需要设置哪个是默认供应商即可
            supplierGoodsService.changeZbDefaultSupplierGoods(orderItem.getGoodsId(), orderItem.getSupplierId(), orderItem.getGoodsPrice());


            //1.总部供应商清单中有此货品的---选出来
//            List<SupplierGoods> list_zb_suppliergoods = supplierGoodsService.listZbSupplierByGoodsId2(orderItem.getGoodsId());
//            list_zb_suppliergoods.forEach(item -> {
//                if (item.getSupplierid() != orderItem.getSupplierId()) {//如果清单中有这个供应商了,那么就将其他的删除--他自己不要删除
//                    supplierGoodsService.remove(new QueryWrapper<SupplierGoods>().eq("goodsid", item.getGoodsid()).eq("supplierId", item.getSupplierid()));
//                }
//            });
            //2.查看这里面是否有当前supplierId
            //再查询一次
//            List<SupplierGoods> list_zb_suppliergoods2 = supplierGoodsService.listZbSupplierByGoodsId2(orderItem.getGoodsId());
//            if (list_zb_suppliergoods2.isEmpty()) {
//                //添加商品
//                SupplierGoods supplierGoods = new SupplierGoods();
//                supplierGoods.setGoodsid(orderItem.getGoodsId());
//                supplierGoods.setGoodsPrice(orderItem.getGoodsPrice());
//                supplierGoods.setSupplierid(orderItem.getSupplierId());
//                supplierGoods.setDefault(true);
//                supplierGoodsService.save(supplierGoods);
//            } else {//如果存在，则修改价格
//                SupplierGoods supplierGoods = list_zb_suppliergoods2.get(0);
//                supplierGoods.setGoodsPrice(orderItem.getGoodsPrice());
//                supplierGoodsService.updateById(supplierGoods);
//            }
        }
        return Result.success();
    }

    @GetMapping("changeSupplierByGoods")
    @Transactional
    public Result changeSupplierByGoods(@RequestParam("uid") int uid,
                                        @RequestParam("goodsId") long goodsId,
                                        @RequestParam("supplierId") int supplierId,
                                        @RequestParam("goodsPrice") String goodsPrice) {
        //修改清单---只能是厨师长来修改
        if (roleService.isRoleByUid(uid, RoleTags.CSZ)) {

            User user = userService.getById(uid);


            List<SupplierGoodsShopBean> list_old_bind = supplierGoodsService.listMdGoodsShopSuppByGoodsIdMdId(goodsId, user.getMdId());
            list_old_bind.forEach(item -> {
                if (item.getSupplierid() != supplierId) {//如果清单中有这个供应商了,那么就将其他的删除--他自己不要删除
                    supplierGoodsService.remove(new QueryWrapper<SupplierGoods>().eq("goodsid", item.getGoodsid()).eq("supplierId", item.getSupplierid()));
                }
            });
            //查看当前供应商清单中是否有这个货品----没有就添加---有的话就修改价格
            List<SupplierGoods> list_supplier_goods = supplierGoodsService.lambdaQuery().eq(SupplierGoods::getGoodsid, goodsId)
                    .eq(SupplierGoods::getSupplierid, supplierId).list();

            if (list_supplier_goods.isEmpty()) {
                //添加商品
                SupplierGoods supplierGoods = new SupplierGoods();
                supplierGoods.setGoodsid(goodsId);
                supplierGoods.setGoodsPrice(goodsPrice);
                supplierGoods.setSupplierid(supplierId);
                supplierGoodsService.save(supplierGoods);
            } else {//如果存在，则修改价格
                SupplierGoods supplierGoods = list_supplier_goods.get(0);
                supplierGoods.setGoodsPrice(goodsPrice);
                supplierGoodsService.updateById(supplierGoods);
            }
            return Result.success();
        } else {
            return Result.error("没有权限");
        }
    }

    /**
     * 配送中心---给代送单据--指定供应商
     * 指定的供应商---就是总部供应商中的清单里的货品
     */
    @PostMapping("changeSupplierPs")
    @Transactional
    public Result changeSupplierPs(@RequestParam(value = "isUpdateList", defaultValue = "false", required = false) boolean isUpdateList, @RequestBody OrderItem orderItem) {
        //1.替换详单---这个详单是合并过的
        String[] subids = orderItem.getSubids().split(",");
        for (String subid : subids) {
            OrderItem item = orderItemService.getById(subid);
            item.setSupplierId2(orderItem.getSupplierId2());
            item.setGoodsPrice2(orderItem.getGoodsPrice2());
            orderItemService.updateById(item);
        }

        //只要 替换就更新总部供应商
        //不要删除了---只替换设置默认供应商即可
        supplierGoodsService.changeZbDefaultSupplierGoods(orderItem.getGoodsId(), orderItem.getSupplierId2(), orderItem.getGoodsPrice2());

//        if (isUpdateList) {
        //从总部供应商中查找--当前供货的总部供应商有谁---然后重新绑定
//            boolean b = supplierGoodsService.deleteByGoodsIdAndSupplierType(orderItem.getGoodsId(), SupplierType.ZB);
//            if (b) {
//                SupplierGoods supplierGoods = new SupplierGoods();
//                supplierGoods.setGoodsid(orderItem.getGoodsId());
//                supplierGoods.setGoodsPrice(orderItem.getGoodsPrice2());
//                supplierGoods.setSupplierid(orderItem.getSupplierId2());
//                supplierGoodsService.save(supplierGoods);
//            }
//        }
        return Result.success();
    }

//    @PostMapping("changeSupplierPs2")
//    @Transactional
//    public Result changeSupplierPs2(@RequestBody OrderItem orderItem) {
//        //1.替换详单---这个详单是合并过的
//        String[] subids = orderItem.getSubids().split(",");
//        for (String subid : subids) {
//            OrderItem item = orderItemService.getById(subid);
//            item.setSupplierId2(orderItem.getSupplierId2());
//            item.setGoodsPrice2(orderItem.getGoodsPrice2());
//            orderItemService.updateById(item);
//        }
//        return Result.success();
//    }

    @GetMapping("listOrderItemDetails")
    public Result listOrderItemDetails(String subids) {
        List<Order> list_orders = new ArrayList<>();
        if (StrUtil.isEmptyIfStr(subids)) {
        } else {
            String[] orderItemIds = subids.split(",");
            List<Long> list_orderitemIds = Arrays.stream(orderItemIds).map(Long::parseLong).toList();
            List<OrderItem> list_items = orderItemService.list(new QueryWrapper<OrderItem>().in("id", list_orderitemIds));
            //门店--档口
            Map<Integer, List<OrderItem>> map_mdId_list_items = list_items.stream().collect(Collectors.groupingBy(OrderItem::getMdId));
            map_mdId_list_items.forEach((mdid, list_md_items) -> {
                Dept dept_md = deptService.getById(mdid);
                //计算订单量
                BigDecimal item_orderCount_total = new BigDecimal("0");
                for (OrderItem mdItem : list_md_items) {
                    item_orderCount_total = item_orderCount_total.add(new BigDecimal(mdItem.getOrderCount())).setScale(1, RoundingMode.HALF_UP);
                    Order order = orderService.getById(mdItem.getOrderId());
                    mdItem.setDept_name(order.getDeptName());

                }
                //虚拟构建order
                Order order_md = new Order();
                order_md.setMdId(mdid);
                order_md.setMdName(dept_md.getDeptName());
                order_md.setCount_goods_total(item_orderCount_total.toPlainString());
                order_md.setList_items(list_md_items);
                list_orders.add(order_md);
            });
        }
        return Result.success(list_orders);
    }


}


















