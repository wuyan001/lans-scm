package com.lans.scm.controller.mobile.xcx;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.*;
import com.lans.scm.common.SupplierType;
import com.lans.scm.json.mobile.OrderPojo;
import com.lans.scm.json.mobile.xcx.ZbSupplierOrderPojo;
import com.lans.scm.service.*;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("xcx/supplier")
public class SupplierXcxController {
    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    UserService userService;
    @Autowired
    DeptService deptService;
    @Autowired
    RoleService roleService;

    @Autowired
    SupplierService supplierService;

    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    SupplierShopsService supplierShopsService;


    /**
     * 一般供应商
     * 配送中心
     * 总部供应商------------有两个来源:配送中心下单,门店下单
     * 都会使用这个接口
     */
    @RequestMapping("/listIdleReceipt")
    public Result listIdleReceipt(int supplierId, String plainTime) {
        List<OrderPojo> list = new ArrayList<>();
        //1.获取未处理的单据
        Supplier supplier = supplierService.getById(supplierId);


        List<OrderItem>     list_items = orderItemService.list(new QueryWrapper<OrderItem>()
                    .eq("supplierId", supplierId)
//                    .eq("orderType", OrderType.CGYS)
                    .eq("orderType", OrderType.YS)
                    .like("plainTime", plainTime)
                    .orderByDesc("id"));

        //应当只有一个单据
        //4.以到货日期进行区分
        OrderPojo order = new OrderPojo();
        order.setOrderType(OrderType.YS);
        order.setExterpurchase(true);
        //到货日期
        order.setPlainTime(plainTime);
        //设置供应商id
        order.setSupplierId(supplierId);
        //几个门店
        long count_md = list_items.stream().map(OrderItem::getMdId).distinct().count();
        order.setCount_md(count_md + "");
        //几个品种
        List<OrderItem> list_supplier_date_items_hb = orderItemService.handler_hb_bygoodsid(list_items);
        order.setCount_orderitem(list_supplier_date_items_hb.size() + "");
        //金额
        BigDecimal money = list_items.stream().map(OrderItem::getMoney).reduce(BigDecimal.ZERO, BigDecimal::add);
        order.setSum(money.setScale(2, RoundingMode.HALF_UP).toString());
        list.add(order);
        return Result.success(list);
    }

    @GetMapping("/listIdleReceipt_zb")
    public Result listIdleReceipt_zb(int supplierId, String plainTime) {
        Supplier supplier = supplierService.getById(supplierId);
        Supplier supplier_pszx = supplierService.getPszx(supplier.getEnterpriseId());
        ArrayList<ZbSupplierOrderPojo> list = new ArrayList<>();
        if (supplier.getType() == SupplierType.ZB) {
            //1.获取配送中心下单给总部供应商的单据---总部下的采购单---1个就是1个
            List<Order> list_purchase_orders = orderService.list(new LambdaQueryWrapper<Order>()
                    .eq(Order::getSupplierId, supplierId)
//                    .eq(Order::getType, OrderType.CGYS_P)
                    .like(Order::getPlainTime, plainTime)
                    .eq(Order::getType, OrderType.CGYS));
            list_purchase_orders.forEach(order -> {
                ZbSupplierOrderPojo bean = new ZbSupplierOrderPojo();
//                bean.setPuchaseName(order.getCreateBy());
                bean.setPuchaseName(supplier_pszx.getSupplierName());
                bean.setExterpurchase(false);
                bean.setBillcode(order.getCode());
                bean.setPlainTime(plainTime);
                List<OrderItem> list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()));
                String money = orderItemService.calTotalMoney(list_items);
                bean.setItemCount(order.getCount());
                bean.setMoney(money);
                bean.setOrderIds(order.getId() + "");
                //已验收数量
                long count_weight_back = list_items.stream().filter(item -> item.getState() == OrderItemState.WEIGHTBACKDJ).count();
                bean.setCount_weight_back(count_weight_back);

                //已验收百分比
                float percent = new BigDecimal(count_weight_back + "").multiply(new BigDecimal("100")).divide(new BigDecimal(bean.getItemCount()), 2, RoundingMode.HALF_UP).floatValue();
                bean.setPercent_weight_back(percent);
                list.add(bean);
            });

            //2.获取门店下单的单据---代送---门店->配送中心->总部供应商----这里是虚拟单--只能有一个
            List<Order> list_exterpurchase_supplier_orders = orderService.list(new LambdaQueryWrapper<Order>()
                    .eq(Order::getType, OrderType.CGYS)
                    .like(Order::getPlainTime, plainTime)
                    .eq(Order::getSupplierId, supplier_pszx.getId())
                    .eq(Order::getSupplierId2, supplierId));
            ZbSupplierOrderPojo bean = new ZbSupplierOrderPojo();
            bean.setPuchaseName(supplier_pszx.getSupplierName());
            if (!list_exterpurchase_supplier_orders.isEmpty()) {
                String list_orderIds = list_exterpurchase_supplier_orders.stream().map(order -> order.getId() + "").collect(Collectors.joining(","));
                List<OrderItem> list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                        .inSql(OrderItem::getOrderId, list_orderIds));

                long goods_count = list_items.stream().map(OrderItem::getGoodsId).distinct().count();
                bean.setItemCount(goods_count + ""); //品种数量--去重后
                bean.setExterpurchase(true);
                bean.setPlainTime(plainTime);
                String money = orderItemService.calTotalMoney(list_items);
                bean.setMoney(money);
                bean.setOrderIds(list_orderIds);

                long count_md = list_exterpurchase_supplier_orders.stream().map(Order::getMdId).distinct().count();
                bean.setMdCount(count_md);

                //已验收数量
                long count_weight_back = list_items.stream().filter(item -> item.getState() == OrderItemState.WEIGHTBACKDJ).count();
                bean.setCount_weight_back(count_weight_back);
                //已验收百分比
                float percent = new BigDecimal(count_weight_back + "").multiply(new BigDecimal("100")).divide(new BigDecimal(bean.getItemCount()), 2, RoundingMode.HALF_UP).floatValue();
                bean.setPercent_weight_back(percent);

                list.add(bean);
            }


        }
        return Result.success(list);
    }


    @RequestMapping("/listIdleReceipt_ps")
    public Result listIdleReceipt_ps(int supplierId, String plainTime) {
        List<OrderPojo> list = new ArrayList<>();
        //1.外采详单----未处理的-----未处理的代送单据
//        List<OrderItem> list_items_exterpurchase = orderItemService.list(new QueryWrapper<OrderItem>()
        List<OrderItem> list_items = orderItemService.list(new QueryWrapper<OrderItem>()
                .eq("supplierId", supplierId)
                .eq("orderType", OrderType.YS)
//                .eq("state", OrderState.INIT) //只显示未处理的
//                .eq("goodsSource", GoodsSourceType.EXTERPURCHASE)//未处理的代送
                .like("plainTime", plainTime)
                .orderByDesc("id"));



        //只要一个订单就可以了
        OrderPojo order_pojo = new OrderPojo();
        order_pojo.setOrderType(OrderType.SG);
        order_pojo.setExterpurchase(true);
        order_pojo.setHandler(true);
        //到货日期
        order_pojo.setPlainTime(plainTime);
        //设置供应商id
        order_pojo.setSupplierId(supplierId);
//        addMdAttrs(order_exterpurchase, list_item_dailyXj_no);


        //几个门店
        long count_md = list_items.stream().map(OrderItem::getMdId).distinct().count();
        order_pojo.setCount_md(count_md + "");
        //几个品种
        List<OrderItem> list_supplier_date_items_hb = orderItemService.handler_hb_bygoodsid(list_items);
        order_pojo.setCount_orderitem(list_supplier_date_items_hb.size() + "");
        //金额
        String totalMoney = orderItemService.calTotalMoney(list_supplier_date_items_hb);
        order_pojo.setSum(totalMoney);

        list.add(order_pojo);













        //1.1未处理的外采----不需要每日询价
//        List<OrderItem> list_item_dailyXj_no = list_items_exterpurchase.stream().filter(item -> !item.isDailyXj()).toList();
//        if (!list_item_dailyXj_no.isEmpty()) {
//            //4.以到货日期进行区分
//            OrderPojo order_exterpurchase = new OrderPojo();
//            order_exterpurchase.setOrderType(OrderType.YS);
//            order_exterpurchase.setExterpurchase(true);
//            order_exterpurchase.setHandler(false);
//            //到货日期
//            order_exterpurchase.setPlainTime(plainTime);
//            //设置供应商id
//            order_exterpurchase.setSupplierId(supplierId);
//            addMdAttrs(order_exterpurchase, list_item_dailyXj_no);
//            list.add(order_exterpurchase);
//        }
//        //1.2未处理的外采----需要每日询价
//        List<OrderItem> list_item_dailyXj = list_items_exterpurchase.stream().filter(OrderItem::isDailyXj).toList();
//        if (!list_item_dailyXj.isEmpty()) {
//            //4.以到货日期进行区分
//            OrderPojo order_exterpurchase = new OrderPojo();
//            order_exterpurchase.setOrderType(OrderType.YS);
//            order_exterpurchase.setExterpurchase(true);
//            order_exterpurchase.setHandler(false);
//            order_exterpurchase.setDailyXj(true); //是否需要每日询价---未处理的
//            //到货日期
//            order_exterpurchase.setPlainTime(plainTime);
//            //设置供应商id
//            order_exterpurchase.setSupplierId(supplierId);
//            addMdAttrs(order_exterpurchase, list_item_dailyXj);
//            list.add(order_exterpurchase);
//        }

        //2.已处理的代送单据---包含需要询价的和不需要每日询价的--都在一起
//        List<Order> list_exterpurchase_order_handler = orderService.list(new LambdaQueryWrapper<Order>()
//                .eq(Order::getType, OrderType.CGYS)
//                .like(Order::getPlainTime, plainTime)
//                .eq(Order::getSupplierId, supplierId)
//                .apply("supplierId != supplierId2"));




        //2.1 已处理的合同单据
//        List<Order> list_handler_dailyXj_no = list_exterpurchase_order_handler.stream().filter(item -> !item.isDailyXj()).toList();
//
//        if (!list_handler_dailyXj_no.isEmpty()) {
//            List<Long> list_order_ids = list_handler_dailyXj_no.stream().map(Order::getId).toList();
//            List<OrderItem> list_exterpurchase_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
//                    .in(OrderItem::getOrderId, list_order_ids));
//
//            OrderPojo order_exterpurchase_handler = new OrderPojo();
//            order_exterpurchase_handler.setOrderType(OrderType.CGYS);
//            order_exterpurchase_handler.setExterpurchase(true);
//            order_exterpurchase_handler.setHandler(true);
//            order_exterpurchase_handler.setDailyXj(false);
//            //到货日期
//            order_exterpurchase_handler.setPlainTime(plainTime);
//            //设置供应商id
//            order_exterpurchase_handler.setSupplierId(supplierId);
//            addMdAttrs(order_exterpurchase_handler, list_exterpurchase_items);
//            list.add(order_exterpurchase_handler);
//        }
        //2.2 已处理的外采询价单据
//        List<Order> list_handler_dailyXj = list_exterpurchase_order_handler.stream().filter(Order::isDailyXj).toList();
//
//        if (!list_handler_dailyXj.isEmpty()) {
//            List<Long> list_order_ids = list_handler_dailyXj.stream().map(Order::getId).toList();
//            List<OrderItem> list_exterpurchase_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
//                    .in(OrderItem::getOrderId, list_order_ids));
//
//
//            OrderPojo order_exterpurchase_handler = new OrderPojo();
//            order_exterpurchase_handler.setOrderType(OrderType.CGYS);
//            order_exterpurchase_handler.setExterpurchase(true);
//            order_exterpurchase_handler.setHandler(true);
//            order_exterpurchase_handler.setDailyXj(true);
//            //到货日期
//            order_exterpurchase_handler.setPlainTime(plainTime);
//            //设置供应商id
//            order_exterpurchase_handler.setSupplierId(supplierId);
//            addMdAttrs(order_exterpurchase_handler, list_exterpurchase_items);
//            list.add(order_exterpurchase_handler);
//        }


        //3.直送单据--仓配的--默认就是已处理
//        List<Order> list_zhisong_order = orderService.list(new LambdaQueryWrapper<Order>()
//                .eq(Order::getType, OrderType.CGYS)
//                .like(Order::getPlainTime, plainTime)
//                .eq(Order::getSupplierId, supplierId)
//                .apply("supplierId = supplierId2"));
//        if (!list_zhisong_order.isEmpty()) {
//            List<Long> list_order_ids = list_zhisong_order.stream().map(Order::getId).toList();
//            List<OrderItem> list_zhisong_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
//                    .in(OrderItem::getOrderId, list_order_ids));
//            OrderPojo order_zhisong = new OrderPojo();
//            order_zhisong.setOrderType(OrderType.CGYS);
//            order_zhisong.setExterpurchase(false);
//            order_zhisong.setHandler(true);
//            //到货日期
//            order_zhisong.setPlainTime(plainTime);
//            //设置供应商id
//            order_zhisong.setSupplierId(supplierId);
//            addMdAttrs(order_zhisong, list_zhisong_items);
//            list.add(order_zhisong);
//        }


        return Result.success(list);

    }

    /**
     * 需要依据角色来获取---是厨师长还是采购
     * 厨师长---只能获取自己门店下档口的数据
     * 采购----可以获取所有门店的数据
     * 供应商获取到货日期下的货品---采购
     * 需要区分是否已经关单---关单的和没关单的显示的不一样
     * 区分上午,下午
     */
    @RequestMapping("/getDateItemsBySupplierIdAndPlaintime")
    public Result getDateItemsBySupplierIdAndPlaintime(int uid, int supplierId, String plainTime) {


        List<OrderItem> list_items = orderItemService.list(new QueryWrapper<OrderItem>()
                .eq("supplierId", supplierId)
                .eq("orderType", OrderType.YS)
//                .eq("state", OrderState.INIT) //只显示未处理的
//                .eq("goodsSource", GoodsSourceType.EXTERPURCHASE)//未处理的代送
                .like("plainTime", plainTime)
                .orderByDesc("id"));



        return Result.success(list_items);

    }

    @RequestMapping("/getDateItemsBySupplierIdAndPlaintimePs")
    public Result getDateItemsBySupplierIdAndPlaintimePs(int uid, int supplierId2, String plainTime,
                                                         Boolean exterpurchase,
                                                         Boolean dailyXj,
                                                         Boolean handler) {
        List<OrderItem> list_items = new ArrayList<>();
        if (roleService.isRoleByUid(uid, RoleTags.PSZX)) {//配送配送中心--
            //依据uid，查找supplier——pszx
            User user = userService.getById(uid);
            Supplier supplier_pszx = supplierService.getPszx(user.getEnterpriseId());

            if (exterpurchase) {
                if (handler) { //代送已处理
                    List<Order> list_exterpurchase_order_handler = orderService.list(new LambdaQueryWrapper<Order>()
                            .eq(Order::getType, OrderType.CGYS)
                            .like(Order::getPlainTime, plainTime)
                            .eq(Order::getSupplierId, supplier_pszx.getId())
                            .eq(Order::getSupplierId2, supplierId2));
//                        .apply("supplierId != supplierId2"));
                    if (!list_exterpurchase_order_handler.isEmpty()) {
                        List<Long> list_order_ids = list_exterpurchase_order_handler.stream().map(Order::getId).toList();
                        list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                                .in(OrderItem::getOrderId, list_order_ids));
                    }
                } else { //代送未处理
                    list_items = orderItemService.list(new QueryWrapper<OrderItem>()
                            .eq("supplierId", supplier_pszx.getId())
                            .eq("supplierId2", supplierId2)
                            .eq("orderType", OrderType.SG)
                            .eq("state", OrderState.INIT) //只显示未处理的
                            .eq("dailyXj", dailyXj)
                            .eq("goodsSource", GoodsSourceType.EXTERPURCHASE)//未处理的代送
                            .like("plainTime", plainTime)
                            .orderByDesc("id"));
                }
            } else {//直送的
                List<Order> list_zhisong_order = orderService.list(new LambdaQueryWrapper<Order>()
                        .eq(Order::getType, OrderType.CGYS)
                        .like(Order::getPlainTime, plainTime)
                        .eq(Order::getSupplierId, supplier_pszx.getId())
//                        .eq(Order::getSupplierId2, supplierId2)
                        .apply("supplierId = supplierId2"));
                if (!list_zhisong_order.isEmpty()) {
                    List<Long> list_order_ids = list_zhisong_order.stream().map(Order::getId).toList();
                    list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                            .in(OrderItem::getOrderId, list_order_ids));

                }
            }
        }


//        if (state.equals("1")) { //采购获取----已关单
//            list_items = orderItemService.getWeightItems(list_items);
//        } else if (state.equals("2")) {//采购获取---未关单
//            list_items = orderItemService.getUnweightItems(list_items);
//        } else if (state.equals("3")) { //是供应商----获取的是所有的----供应商--不区分是否已关单
//
//        }
//        List<OrderItem> list_supplier_plaintime_items_hb = orderItemService.handler_hb_bygoodsid(list_items);
        List<OrderItem> list_supplier_plaintime_items_hb = orderItemService.handler_hb_bygoodsid(list_items);
        return Result.success(list_supplier_plaintime_items_hb);

    }

    /**
     * 供应商获取到货日期下的门店货品---分拣
     * 区分采购和厨师长
     */
    @RequestMapping("/getMdItemsBySupplierIdAndPlaintime")
    public Result getMdItemsBySupplierIdAndPlaintime(int uid, int supplierId, String plainTime) {

        List<OrderPojo> list = new ArrayList<>();
        List<OrderItem> list_items = new ArrayList<>();
            User user = userService.getById(uid);
        if (roleService.isRoleByUid(uid, RoleTags.CSZ)) { //厨师长
            list_items = orderItemService.list(new QueryWrapper<OrderItem>()
                    .like("plainTime", plainTime)
                    .eq("supplierId", supplierId)
//                    .eq("state", OrderItemState.INIT)
                    .eq("orderType", OrderType.YS)
                    .eq("mdId", user.getDeptId()));
        } else if (roleService.isRoleByUid(uid, RoleTags.GYS)) {//供应商
            Supplier supplier = supplierService.getById(supplierId);
            if (supplier.getType() == SupplierType.NORMAL) { //一般供应商
                list_items = orderItemService.list(new QueryWrapper<OrderItem>()
                        .like("plainTime", plainTime)
                        .eq("orderType", OrderType.YS)
                        .eq("supplierId", supplierId));
            } else if (supplier.getType() == SupplierType.ZB) { //总部供应商---配送中心下的单还是从门店过来的单
                //获取门店下的已处理的代送详单

                //获取配送中心
//                Supplier supplier_pszx = supplierService.getPszx(supplier.getEnterpriseId());
//
//                List<Order> list_exterpurchase_order_handler = orderService.list(new LambdaQueryWrapper<Order>()
//                        .eq(Order::getType, OrderType.YS)
//                        .like(Order::getPlainTime, plainTime)
//                        .eq(Order::getSupplierId, supplier_pszx.getId())
//                        .eq(Order::getSupplierId2, supplierId));
//                if (!list_exterpurchase_order_handler.isEmpty()) {
//                    List<Long> list_order_ids = list_exterpurchase_order_handler.stream().map(Order::getId).toList();
//                    list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
//                            .in(OrderItem::getOrderId, list_order_ids));
//                }
            }
        } else if (roleService.isRoleByUid(uid, RoleTags.PSZX)) { //配送中心-----查询的是自己下单的--下方看的是门店下的单
            list_items = orderItemService.list(new QueryWrapper<OrderItem>()
                    .like("plainTime", plainTime)
                    .eq("orderType", OrderType.YS) //如果是查询自己下的单---那么这里就不对了
                    .eq("deptId", user.getDeptId())
                    .eq("supplierId", supplierId));
        }


        //5.按照门店进行分单
        Map<Integer, List<OrderItem>> map_supplier_md_items = list_items.stream().collect(Collectors.groupingBy(OrderItem::getMdId));
        map_supplier_md_items.forEach((mdid, list_supplier_md_items) -> {
            OrderPojo bean = new OrderPojo();
            if (mdid == 0) { //配送中心给总部供应商下的订单----配送中心给总部供应商下的订单
                bean.setMdName("配送中心");
            } else {
                Dept dept_md = deptService.getById(mdid);
                bean.setMdId(mdid);
                bean.setMdName(dept_md.getDeptName());
                bean.setLinkman(dept_md.getManager());
                bean.setLinkmanmobile(dept_md.getPhone());
            }


            //几个品种
            List<OrderItem> list_supplier_md_items_hb = orderItemService.handler_hb_bygoodsid(list_supplier_md_items);
            bean.setCount_orderitem(list_supplier_md_items_hb.size() + "");
            //金额
            String totalMoney = orderItemService.calTotalMoney(list_supplier_md_items_hb);
            bean.setSum(totalMoney);
            //详单
            bean.setList_orderitems(list_supplier_md_items_hb);
            list.add(bean);
        });
        return Result.success(list);
    }
    @RequestMapping("/getMdItemsByOrderId")
    public Result getMdItemsByOrderId(long orderId) {
        Order order = orderService.getById(orderId);
        List<OrderItem> list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId));
        OrderPojo bean = new OrderPojo();
        bean.setMdId(order.getMdId());
        bean.setMdName(order.getDeptName());
        bean.setLinkman(order.getLinkman());
        bean.setLinkmanmobile(order.getLikmanmobile());
        bean.setCount_orderitem(list_items.size()+"");
        String totalMoney = orderItemService.calTotalMoney(list_items);
        bean.setSum(totalMoney);
        bean.setList_orderitems(list_items);


        ArrayList<OrderPojo> list_result = new ArrayList<>();
        list_result.add(bean);
        return Result.success(list_result);

    }
    @RequestMapping("/getMdItemsBySupplierIdAndPlaintimePs")
    public Result getMdItemsBySupplierIdAndPlaintimePs(int uid, int supplierId2, String plainTime,
                                                       boolean exterpurchase,
                                                       boolean dailyXj,
                                                       boolean handler) {

        List<OrderPojo> list = new ArrayList<>();
        List<OrderItem> list_items = new ArrayList<>();
        if (roleService.isRoleByUid(uid, RoleTags.PSZX)) { //配送中心
            User user = userService.getById(uid);
            Supplier supplier_pszx = supplierService.getPszx(user.getEnterpriseId());
            if (exterpurchase) {
                if (handler) { //代送已处理
                    List<Order> list_exterpurchase_order_handler = orderService.list(new LambdaQueryWrapper<Order>()
                            .eq(Order::getType, OrderType.CGYS)
                            .like(Order::getPlainTime, plainTime)
                            .eq(Order::getSupplierId, supplier_pszx.getId())
                            .eq(Order::getSupplierId2, supplierId2));
//                        .apply("supplierId != supplierId2"));
                    if (!list_exterpurchase_order_handler.isEmpty()) {
                        List<Long> list_order_ids = list_exterpurchase_order_handler.stream().map(Order::getId).toList();
                        list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                                .in(OrderItem::getOrderId, list_order_ids));
                    }
                } else { //代送未处理
                    list_items = orderItemService.list(new QueryWrapper<OrderItem>()
                            .eq("supplierId", supplier_pszx.getId())
                            .eq("supplierId2", supplierId2)
                            .eq("orderType", OrderType.SG)
                            .eq("dailyXj", dailyXj)
                            .eq("state", OrderState.INIT) //只显示未处理的
                            .eq("goodsSource", GoodsSourceType.EXTERPURCHASE)//未处理的代送
                            .like("plainTime", plainTime)
                            .orderByDesc("id"));
                }
            } else {//直送的
                List<Order> list_zhisong_order = orderService.list(new LambdaQueryWrapper<Order>()
                        .eq(Order::getType, OrderType.CGYS)
                        .like(Order::getPlainTime, plainTime)
                        .eq(Order::getSupplierId, supplier_pszx.getId())
//                        .eq(Order::getSupplierId2, supplierId2)
                        .apply("supplierId = supplierId2"));
                if (!list_zhisong_order.isEmpty()) {
                    List<Long> list_order_ids = list_zhisong_order.stream().map(Order::getId).toList();
                    list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                            .in(OrderItem::getOrderId, list_order_ids));

                }
            }
//            list_items = orderItemService.list(new QueryWrapper<OrderItem>()
//                    .eq("plainTime", plainTime)
//                    .eq("orderType", OrderType.SG)
//                    .eq("supplierId2", supplierId2));
        }


//        if (state.equals("1")) { //已关单的
//            list_items = orderItemService.getWeightItems(list_items);
//        } else if (state.equals("2")) {//未关单的
//            list_items = orderItemService.getUnweightItems(list_items);
//        } else if (state.equals("3")) { //供应商获取----要获取的是所有的---1，2是采购获取的
//
//        }
        //5.按照门店进行分单
        Map<Integer, List<OrderItem>> map_supplier_md_items = list_items.stream().collect(Collectors.groupingBy(OrderItem::getMdId));
        map_supplier_md_items.forEach((mdid, list_supplier_md_items) -> {
            OrderPojo bean = new OrderPojo();
            if (mdid == 0) { //配送中心给总部供应商下的订单----配送中心给总部供应商下的订单
                bean.setMdName("配送中心");
            } else {
                Dept dept_md = deptService.getById(mdid);
                bean.setMdId(mdid);
                bean.setMdName(dept_md.getDeptName());
                bean.setLinkman(dept_md.getManager());
                bean.setLinkmanmobile(dept_md.getPhone());
            }


            //几个品种
            List<OrderItem> list_supplier_md_items_hb = orderItemService.handler_hb_bygoodsid(list_supplier_md_items);
            bean.setCount_orderitem(list_supplier_md_items_hb.size() + "");
            //金额
            String totalMoney = orderItemService.calTotalMoney(list_supplier_md_items_hb);
            bean.setSum(totalMoney);
            //详单
            bean.setList_orderitems(list_supplier_md_items_hb);
            list.add(bean);
        });
        return Result.success(list);
    }

    /**
     * 创建临时供应商--哪个门店创建的，关于哪个商品绑定的
     */
    @Transactional
    @PostMapping("/createTempSupplier")
    public Result createTempSupplier(int mdId, @RequestBody Supplier supplier) {

        if (StrUtil.isEmptyIfStr(supplier.getSupplierName())){

             return  Result.error("供应商名称不可为空");
        }

        //创建供应商
        try {
            supplierService.save(supplier);
            supplierShopsService.save(new SupplierShops(mdId, supplier.getId()));
        } catch (DuplicateKeyException e) {
            return Result.error(supplier.getSupplierName() + "已经存在,无需重复创建");
        } catch (Exception e) {
            return Result.error(e.toString());
        }
        return Result.success(supplier);
    }


    @GetMapping("/getZBSuppliers")
    public Result getZBSuppliers(int enterpriseId) {
        List<Supplier> list = supplierService.list(new QueryWrapper<Supplier>().eq("enterpriseId", enterpriseId).eq("type", SupplierType.ZB));
        return Result.success(list);
    }

    private void addMdAttrs(OrderPojo orderPojo, List<OrderItem> list_items) {
        //几个门店
        long count_md = list_items.stream().map(OrderItem::getMdId).distinct().count();
        orderPojo.setCount_md(count_md + "");
        //几个品种
        List<OrderItem> list_supplier_date_items_hb = orderItemService.handler_hb_bygoodsid(list_items);
        orderPojo.setCount_orderitem(list_supplier_date_items_hb.size() + "");
        //金额
        String totalMoney = orderItemService.calTotalMoney(list_supplier_date_items_hb);
        orderPojo.setSum(totalMoney);
        if (orderPojo.isExterpurchase()) {
            String totalMoney2 = orderItemService.calTotalMoney2(list_supplier_date_items_hb);
            orderPojo.setSum2(totalMoney2);//进货金额
        }

    }

}

















