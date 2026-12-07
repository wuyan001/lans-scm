package com.lans.scm.controller.mobile.xcx;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.*;
import com.lans.scm.json.mobile.OrderPojo;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("xcx/cg")
public class CgXcxController {
    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    RoleService roleService;
    @Autowired
    UserService userService;
    @Autowired
    CgTemplateItemService cgTemplateItemService;
    @Autowired
    DeptService deptService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    XyOrderService xyOrderService;
    @Autowired
    XyItemService xyItemService;

    /**
     * uid依据角色来区分---是厨师长获取单据还是总采购获取单据
     * 以日期分单据----以供应商为列表
     * 只获取没有关单的
     */
    @RequestMapping("/listIdelReceiptByDate")
    public Result listIdelReceiptByDate(int uid, String plainTime) {
//        System.out.println("start::"+System.currentTimeMillis());
        List<OrderPojo> list = new ArrayList<>();
        User user = userService.getById(uid);
        //获取配送中心
        List<OrderItem> list_result_items = new ArrayList<>();
        if (roleService.isRoleByUid(uid, RoleTags.CSZ)) { //厨师长--获取自己档口下的单据
            list_result_items = orderItemService.list(new QueryWrapper<OrderItem>()
                            .eq("mdId", user.getDeptId())
                            .eq("state", OrderItemState.INIT) //只获取没有关单的--pc上的采购单就需要获取所有的了
                            .eq("orderType", OrderType.SG)
//                            .eq("orderType", OrderType.CGYS)
                            .like("plainTime", plainTime)
                            .eq("enterpriseId", user.getEnterpriseId())
            );
//            System.out.println("start11::"+System.currentTimeMillis());

            //可删除
        }
//        else if (roleService.isRoleByUid(uid, RoleTags.PSZX)) { //配送中心
//            list_result_items = orderItemService.list(new QueryWrapper<OrderItem>()
//                    .like("plainTime", plainTime)
//                    .eq("enterpriseId", user.getEnterpriseId())
//                    //TODO: 2025-01-06 14:30 此处有点不妥，只要不是门店下的申购单，那么就是配送中心下的--这个逻辑有待改进
//                    .eq("mdId", 0)
//                    .eq("state", OrderItemState.INIT) //只获取没有关单的
//                    .eq("orderType", OrderType.SG));
//
//        }
        //5.以供应商进行区分
        Map<Integer, List<OrderItem>> map_date_supplierid_items = list_result_items.stream().collect(Collectors.groupingBy(OrderItem::getSupplierId));
        map_date_supplierid_items.forEach((supplierid, list_date_supplier_items) -> {
            Supplier supplier = supplierService.getById(supplierid);
            OrderPojo order = new OrderPojo();
            order.setPlainTime(plainTime);
            if (supplier == null) {
                order.setSupplierName("无供应商");
//                order.setSupplierId(supplierid);
//                order.setPszx(false);
                generateOrder(order, list_date_supplier_items);
                list.add(order);
            }
//            else if (supplier.getType() == SupplierType.PSZX) {
//                order.setSupplierName(supplier.getSupplierName());
//                order.setSupplierId(supplierid);
//                order.setPszx(true);
//                //如果是配送中心---就有直送和代送----将直送和代送进行区分
//                List<OrderItem> list_item_exterpurchase = list_date_supplier_items.stream().filter(item -> item.getGoodsSource() == GoodsSourceType.EXTERPURCHASE).toList();
//                List<OrderItem> list_item_zhisong = list_date_supplier_items.stream().filter(item -> item.getGoodsSource() == GoodsSourceType.WAREHOUSE).toList();
//                if (!list_item_zhisong.isEmpty()) {
//                    order.setExterpurchase(false);
//                    generateOrder(order, list_item_zhisong);
//                    list.add(order);
//                }
//                if (!list_item_exterpurchase.isEmpty()) { //代送不为null
//                    OrderPojo order2 = new OrderPojo();
//                    order2.setPlainTime(plainTime);
//                    order2.setSupplierName(supplier.getSupplierName());
//                    order2.setSupplierId(supplierid);
//                    order2.setPszx(true);
//                    order2.setExterpurchase(true);
//                    generateOrder(order2, list_item_exterpurchase);
//                    list.add(order2);
//                }
//            }
            else { //门店下的单,进行关单
                order.setSupplierName(supplier.getSupplierName());
                //设置供应商
                order.setSupplierId(supplierid);
                //设置是否是配送中心的订单
//                order.setPszx(false);
                order.setPszx(supplier.getType() == SupplierType.PSZX);
                generateOrder(order, list_date_supplier_items);
                list.add(order);
            }


        });
//        System.out.println("end::"+System.currentTimeMillis());
        return Result.success(list);
    }

    @RequestMapping("/listIdelReceiptByDatePs")
    public Result listIdelReceiptByDatePs(int uid, String plainTime, boolean exterpurchase, boolean handler, boolean dailyXj) {
        List<OrderPojo> list = new ArrayList<>();
        //1.应当只有一个单据

        User user = userService.getById(uid);
        //供应商
        Supplier supplier_pszx = supplierService.getPszx(user.getEnterpriseId());
        List<OrderItem> list_items = orderItemService.list(new QueryWrapper<OrderItem>()
                .eq("supplierId", supplier_pszx.getId())
                .eq("orderType", OrderType.YS)
                .like("plainTime", plainTime)
                .orderByDesc("id"));
        OrderPojo order = new OrderPojo();
        //1.获取配送中心名称
        order.setPlainTime(plainTime);
        order.setSupplierName(supplier_pszx.getSupplierName());
        //设置供应商
        order.setSupplierId(uid);
        //门店数量
        long count_md = list_items.stream().map(OrderItem::getMdId).distinct().count();
        order.setCount_md(count_md + "1");
        //种类数量
        long count_items = list_items.stream().map(OrderItem::getGoodsId).distinct().count();
        order.setCount_orderitem(count_items + "");
        //金额
        BigDecimal totalMoney= list_items.stream().map(OrderItem::getMoney).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
        order.setSum(totalMoney.toPlainString());
        order.setHandler(handler);
        order.setExterpurchase(exterpurchase);
        list.add(order);

        return Result.success(list);
    }


    /**
     * 门店下单->配送中心->外采->日询价
     */
    @GetMapping("/listDailyXjItems")
    public Result listDailyXjItems(int uid, String plainTime) {
        User user = userService.getById(uid);
        Supplier supplier_pszx = supplierService.getPszx(user.getEnterpriseId());
        List<OrderItem> list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getEnterpriseId, user.getEnterpriseId())
                .like(OrderItem::getPlainTime, plainTime)
                .eq(OrderItem::getOrderType, OrderType.SG)
                .eq(OrderItem::getState, OrderItemState.INIT)//只展示未关单的
                .eq(OrderItem::isDailyXj, true)
                .eq(OrderItem::getSupplierId, supplier_pszx.getId())
                .orderByDesc(OrderItem::getId));
        //将listItems需要进行合并
        List<OrderItem> list_items_hb = orderItemService.handler_hb_bygoodsid2(list_items);


        //查找配送中心---因为采购员的deptId是配送中心
        Dept dept_pszx = deptService.getPszxDept(user.getEnterpriseId());
        //查找是否已有询价单
        List<XyOrder> list_daily_xyorder = xyOrderService.list(new LambdaQueryWrapper<XyOrder>()
//                .eq(XyOrder::getPlainTime, plainTime)
                .eq(XyOrder::getDeptId, dept_pszx.getId()));
//                .eq(XyOrder::getType, 2));
        List<XyItem> list_xy_items = new ArrayList<>();
        if (!list_daily_xyorder.isEmpty()) {
            //TODO: 2025-09-09 12:25  确保一天只能有一个询价单
            //TODO: 2025-09-09 12:25   如果一天有多个询价单---那么应当使用哪个询价单呢????
            XyOrder xyOrder = list_daily_xyorder.get(0);
            list_xy_items = xyItemService.list(new LambdaQueryWrapper<XyItem>().eq(XyItem::getOrderId, xyOrder.getId()));
        }
        for (OrderItem item : list_items_hb) {
            //TODO: 2025-09-09 12:26  应当使用哪个详单呢
            XyItem xy_item_goods = list_xy_items.stream().filter(xyItem -> xyItem.getGoodsId().equals(item.getGoodsId())).findFirst().orElse(null);

            if (xy_item_goods != null) { //已发布过寻源单
//                List<Integer> list_supplier_ids = Arrays.stream(xy_item_goods.getSupplierIds().split(","))
//                        .map(String::trim)
//                        .map(Integer::parseInt)
//                        .toList();
//                item.setList_supplierIds(list_supplier_ids);
//                item.setCgId(xy_item_goods.getCgId());
//                item.setXyItem(xy_item_goods);

            } else {//此货品未发布寻源--使用默认
                //查找默认匹配的供应商
                List<SupplierGoods> list_supplier_goods = supplierGoodsService.listZbSupplierByGoodsId(user.getEnterpriseId(), item.getGoodsId());
                List<Integer> list_supplierIds = list_supplier_goods.stream().map(SupplierGoods::getSupplierid).toList();
                item.setList_supplierIds(list_supplierIds);
                //查找默认的采购员
                List<CgTemplateItem> list_cg_template_item = cgTemplateItemService.list(new LambdaQueryWrapper<CgTemplateItem>()
                        .eq(CgTemplateItem::getDeptId, dept_pszx.getId())
                        .eq(CgTemplateItem::getGoodsId, item.getGoodsId()));
                if (!list_cg_template_item.isEmpty()) {
                    item.setCgId(list_cg_template_item.get(0).getCgId());
                }
            }

        }
        ;
        return Result.success(list_items_hb);
    }

    private void generateOrder(OrderPojo order, List<OrderItem> list_items) {
        //门店数量
        long count_md = list_items.stream().map(OrderItem::getMdId).distinct().count();
        order.setCount_md(count_md + "");
        //种类数量
        long count_items = list_items.stream().map(OrderItem::getGoodsId).distinct().count();
        order.setCount_orderitem(count_items + "");
        //金额
        String totalMoney = orderItemService.calTotalMoney(list_items);
        order.setSum(totalMoney);
        order.setList_orderitems(list_items);
        order.setState("2");//未关单
    }

    @RequestMapping("/listIdelReceiptByDate_cg")
    public Result listIdelReceiptByDate_cg(int uid, String plainTime) {
        List<OrderPojo> list = new ArrayList<>();
        List<OrderItem> list_result = orderItemService.list(new QueryWrapper<OrderItem>().like("plainTime", plainTime).eq("cgId", uid));


        //5.虽然是同一天,但是同一天,也会区分上午/下午
        Map<Date, List<OrderItem>> map_date_ampm = list_result.stream().collect(Collectors.groupingBy(OrderItem::getPlainTime));
        map_date_ampm.forEach((date_ampm, list_ampm_items) -> {
            //5.以供应商进行区分--总部供应商区分
            Map<Integer, List<OrderItem>> map_date_supplierid_items = list_ampm_items.stream().collect(Collectors.groupingBy(OrderItem::getSupplierId2));
            map_date_supplierid_items.forEach((supplierid, list_date_supplier_items) -> {
                Supplier supplier = supplierService.getById(supplierid);
                OrderPojo order = new OrderPojo();
                order.setPlainTime(DateUtils.format(date_ampm));
                //供应商名称
                if (supplier == null) { //无供应商
                    order.setSupplierName("无供应商");
                } else {
                    order.setSupplierName(supplier.getSupplierName());
                }
                //设置供应商
                order.setSupplierId(supplierid);
                //门店数量
                long count_md = list_date_supplier_items.stream().map(OrderItem::getMdId).distinct().count();
                order.setCount_md(count_md + "");
                //种类数量
                long count_items = list_date_supplier_items.stream().map(OrderItem::getGoodsId).distinct().count();
                order.setCount_orderitem(count_items + "");
                //金额
                String totalMoney = orderItemService.calTotalMoney2(list_date_supplier_items);
                order.setSum(totalMoney);

                order.setState("2");//未关单----随便设置的
                list.add(order);

            });


        });


        return Result.success(list);
    }

    /**
     * 1.采购员登陆后----获取单据的列表
     */
//    @RequestMapping("/listIdleReceipt_pszx_cg")
//    public Result listIdleReceipt_pszx_cg(int cgId, int enterpriseId) {
//        List<OrderPojo> list = new ArrayList<>();
//        List<OrderItem> list_items = new ArrayList<>();
//
//        //1.获取自己的采购清单
//        List<CgTemplateItem> list_items_cg = cgTemplateItemService.list(new QueryWrapper<CgTemplateItem>().eq("cgId", cgId));
//        if (list_items_cg.isEmpty()) {
//            return Result.success(list);
//        }
//
//
//        //2.获取配送中心供应商
//        Supplier supplier = supplierService.getPszx(enterpriseId);
//        //3.获取配送中心的详单
//        List<OrderItem> list_items_pszx = orderItemService.list(new QueryWrapper<OrderItem>()
//                .eq("supplierId", supplier.getId())
//                .eq("orderType", OrderType.SG)
//                .ne("state", OrderState.END)
//                .orderByDesc("id") //取最后的500条数据
//                .last("limit 500"));
//        //4.从这些里面将属于自己采购的东西取出来
//
//        List<Integer> list_cg_goodsIds = list_items_cg.stream().map(CgTemplateItem::getGoodsId).toList();
//
//        for (OrderItem item : list_items_pszx) {
//            if (list_cg_goodsIds.contains(item.getGoodsId())) {
//                list_items.add(item);
//            }
//        }
//        //4.以到货日期进行区分
//        Map<Date, List<OrderItem>> map_supplier_date_items = list_items.stream().collect(Collectors.groupingBy(OrderItem::getPlainTime));
//        map_supplier_date_items.forEach((date, list_supplier_date_items) -> {
//            OrderPojo order = new OrderPojo();
////            order.setOrderType(type);
//            //到货日期
//            order.setPlainTime(DateUtils.format_ymd2(date));
//            //设置供应商id
////            order.setSupplierId(supplierId);
//            //几个门店
//            long count_md = list_supplier_date_items.stream().map(OrderItem::getMdId).distinct().count();
//            order.setCount_md(count_md + "");
//            //几个品种
//            List<OrderItem> list_supplier_date_items_hb = orderItemService.handler_hb_bygoodsid(list_supplier_date_items);
//            order.setCount_orderitem(list_supplier_date_items_hb.size() + "");
//            //金额
//            String totalMoney = orderItemService.calTotalMoney(list_supplier_date_items_hb);
//            order.setSum(totalMoney);
//            list.add(order);
//        });
//        //将list按照日期排序--反序即可
//        list.sort(Comparator.comparing(OrderPojo::getPlainTime).reversed());
//        return Result.success(list);
//    }


//    @RequestMapping("/getDateItemsByCgIdAndPlaintime")
//    public Result getDateItemsByCgIdAndPlaintime(int cgId, int supplierId2, String plainTime) {
//
////        //1.获取配送中心
////        Supplier supplier_pszx = supplierService.getPszx(enterpriseId);
////        //2.获取配送中心的单据
////        List<OrderItem> list_items_pszx = orderItemService.list(new QueryWrapper<OrderItem>()
////                .eq("plainTime", plainTime)
////                .eq("orderType", OrderType.DK)
////                .eq("supplierId", supplier_pszx.getId()));
////        //3.获取采购员的采购清单
////        List<Integer> list_cg_goodsIds = cgTemplateItemService.list(new QueryWrapper<CgTemplateItem>().eq("cgId", cgId)).stream().map(CgTemplateItem::getGoodsId).toList();
////       //4.将属于这个采购的商品取出来
////        List<OrderItem> list_items = list_items_pszx.stream().filter(item -> list_cg_goodsIds.contains(item.getGoodsId())).toList();
////       //5.处理合并
////        List<OrderItem> list_supplier_plaintime_items_hb = orderItemService.handler_hb_bygoodsid(list_items);
//
//
//        List<OrderItem> list_cg_items = orderItemService.list(new QueryWrapper<OrderItem>().like("plainTime", plainTime).eq("cgId", cgId).eq("supplierId2", supplierId2));
//        Map<Integer, List<OrderItem>> map_list_items_hb = list_cg_items.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));
//        List<OrderItem> list_result = new ArrayList<>();
//        map_list_items_hb.forEach((goodsId, list_items_hb) -> {
//            //进行合并---计算总订货量
//            BigDecimal bigDecimal_sum = new BigDecimal("0");
//            for (OrderItem item_hb : list_items_hb) {
//                bigDecimal_sum = bigDecimal_sum.add(new BigDecimal(item_hb.getOrderCount()));
//            }
//            //取第一个即可----修改其订货量
//            OrderItem item = list_items_hb.get(0);
//            item.setOrderCount(bigDecimal_sum.toPlainString());
//            list_result.add(item);
//        });
//        return Result.success(list_result);
//
//    }


//    @RequestMapping("/getMdItemsByCgIdAndPlaintime")
//    public Result getMdItemsByCgIdAndPlaintime(int cgId, int supplierId2, String plainTime) {
//
//        List<OrderPojo> list = new ArrayList<>();
////        //1.获取配送中心
////        Supplier supplier_pszx = supplierService.getPszx(enterpriseId);
////        //2.获取配送中心的数据
////        //2.获取配送中心的单据
////        List<OrderItem> list_items_pszx = orderItemService.list(new QueryWrapper<OrderItem>()
////                .eq("plainTime", plainTime)
////                .eq("orderType", OrderType.DK)
////                .eq("supplierId", supplier_pszx.getId()));
////        //3.获取采购员的采购清单
////        List<Integer> list_cg_goodsIds = cgTemplateItemService.list(new QueryWrapper<CgTemplateItem>().eq("cgId", cgId)).stream().map(CgTemplateItem::getGoodsId).toList();
////
////        //4.将属于这个采购的商品取出来
////        List<OrderItem> list_items = list_items_pszx.stream().filter(item -> list_cg_goodsIds.contains(item.getGoodsId())).toList();
//
//
//        List<OrderItem> list_cg_items = orderItemService.list(new QueryWrapper<OrderItem>().like("plainTime", plainTime).eq("cgId", cgId).eq("supplierId2", supplierId2));
//
//        //5.按照门店进行分单
//        Map<Integer, List<OrderItem>> map_supplier_md_items = list_cg_items.stream().collect(Collectors.groupingBy(OrderItem::getMdId));
//        map_supplier_md_items.forEach((mdid, list_supplier_md_items) -> {
//            OrderPojo bean = new OrderPojo();
//            if (mdid == 0) { //配送中心给总部供应商下的订单----配送中心给总部供应商下的订单
//                bean.setMdName("配送中心");
//            } else {
//                Dept dept_md = deptService.getById(mdid);
//                bean.setMdId(mdid);
//                bean.setMdName(dept_md.getDeptName());
//                bean.setLinkman(dept_md.getManager());
//                bean.setLinkmanmobile(dept_md.getPhone());
//            }
//
//
//            //几个品种
//            List<OrderItem> list_supplier_md_items_hb = orderItemService.handler_hb_bygoodsid(list_supplier_md_items);
//            bean.setCount_orderitem(list_supplier_md_items_hb.size() + "");
//            //金额
//            String totalMoney = orderItemService.calTotalMoney(list_supplier_md_items_hb);
//            bean.setSum(totalMoney);
//            //详单
//            bean.setList_orderitems(list_supplier_md_items_hb);
//            list.add(bean);
//        });
//        return Result.success(list);
//    }


}
