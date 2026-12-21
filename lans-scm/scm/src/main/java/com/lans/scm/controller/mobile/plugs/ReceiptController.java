package com.lans.scm.controller.mobile.plugs;


import cn.hutool.core.exceptions.CheckedUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.*;
import com.lans.scm.json.mobile.OrderPlugBean;
import com.lans.scm.json.mobile.UserInfoBean;
import com.lans.scm.service.*;
import com.lans.scm.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/plug/receipt")
public class ReceiptController {
    @Autowired
    UserService userService;
    @Autowired
    DeptService deptService;
    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    RoleService roleService;
    @Autowired
    OrderChukuService orderChukuService;
    @Autowired
    OrderRukuService orderRukuService;
    @Autowired
    OrdersSaleService ordersSaleService;
    @Autowired
    OrderItemSaleService orderItemSaleService;
    @Autowired
    OrderItemPurchaseService orderItemPurchaseService;
    @Autowired
    OrderItemPurchaseDetailService orderItemPurchaseDetailService;
    @Autowired
    private OrdersPurchaseService ordersPurchaseService;
    @Autowired
    private OrdersSaleOutinvService ordersSaleOutinvService;
    @Autowired
    private OrderItemSaleinvoutService orderItemSaleinvoutService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    InventoryFlowService inventoryFlowService;
    @Autowired
    InventoryZyService inventoryZyService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    UnitCheckUtils unitCheckUtils;

    @PostMapping("/login")
    public Result login(@RequestBody Map<String, String> map) {
        //1.校验账号，密码
        String username = map.get("account");
        String password = map.get("password");
        User user = userService.getOne(new QueryWrapper<User>().eq("username", username).eq("password", password));
        if (user != null) {
            UserInfoBean bean = new UserInfoBean();
            bean.setUid(user.getId());
            //因为档口人员也可以登录
            Dept dept_md = deptService.queryUpperMD(user.getDeptId());
            if (dept_md != null) {//门店
                bean.setDeptId(dept_md.getId());
                bean.setAdmin(false);
            } else {//配送中心
                bean.setDeptId(user.getDeptId());
                bean.setAdmin(true);
            }
            bean.setNickname(user.getNickname());
            return Result.success(bean);
        } else {
            return Result.error("账号或密码错误");
        }
    }

    /**
     * 插件app---获取未完成的单据---只能是门店
     */
    @RequestMapping("list")
    public Result list(int uid) {
        //加时间限制---前后一周
        var currentDate = LocalDate.now();
        // 计算一周前的起始时间
        var lastWeekStart = currentDate.minusDays(3);
        // 计算一周后的起始时间
        var nextWeekStart = currentDate.plusDays(3);
        var formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        var lastWeekStartStr = lastWeekStart.format(formatter);
        var nextWeekStartStr = nextWeekStart.format(formatter);


//        String today = DateUtils.getToday();

        User user = userService.getById(uid);
        //获取配送中心
        if (roleService.isRoleByUid(uid, RoleTags.PSZX)) { //配送中心

            //1.采购验收单--配送中心
            List<OrdersPurchase> list_orders = ordersPurchaseService.lambdaQuery()
                    .gt(OrdersPurchase::getCreateTime, lastWeekStart)
                    .lt(OrdersPurchase::getCreateTime, nextWeekStart)
                    .eq(OrdersPurchase::getDeliveryType, DeliveryType.ZHISONG)//需要直送的
                    .eq(OrdersPurchase::getType, PurchaseType.ys)//获取验收单
                    .eq(OrdersPurchase::getEnterpriseId, user.getEnterpriseId())//企业需对应获取
                    .isNull(OrdersPurchase::getYsTime).list();

            list_orders.forEach(order -> {
                List<OrderItemPurchase> list_items = orderItemPurchaseService.lambdaQuery().eq(OrderItemPurchase::getOrderId, order.getId()).list();
                order.setList_items(list_items);
            });
            //2.销售订单---配送中心
            List<OrdersSale> list_sales = ordersSaleService.lambdaQuery()
                    .gt(OrdersSale::getCreateTime, lastWeekStart)
                    .lt(OrdersSale::getCreateTime, nextWeekStart)
                    .eq(OrdersSale::getEnterpriseId, user.getEnterpriseId())
                    .isNull(OrdersSale::getFinalInvOutTime)
//                    .isNotNull(OrdersSale::getMdName)//只获取门店下的销售单
                    .list();

            list_sales.forEach(order -> {
                List<OrderItemSale> list_items = orderItemSaleService.lambdaQuery().eq(OrderItemSale::getOrderId, order.getId()).list();
                order.setList_items(list_items);
            });

            //3.进行合并
            List<OrderPlugBean> list_purchases = PlugsOrderConvertUtils.convertPurchases(list_orders);
            List<OrderPlugBean> list_sales2 = PlugsOrderConvertUtils.convertSales(list_sales);
            boolean b = list_purchases.addAll(list_sales2);

            return Result.success(list_purchases);
        } else {  //厨师长,档口订货员--------下的采购单+领料单
            //获取门店的id
            Dept dept_md = deptService.queryMdByUid(uid);
            if (dept_md == null) {
                return Result.error("当前账号下没有订单");
            }
//            List<Order> list = orderService.list(new QueryWrapper<Order>()
//                            .eq("mdId", dept_md.getId())
//                            .eq("state", OrderState.INIT)
//                            .ge("plainTime", lastWeekStartStr)
//                            .le("plainTime", nextWeekStartStr)
//                            .and(wrapper -> wrapper.eq("type", OrderType.YS)
//                                    .or().eq("type", OrderType.PICK))
//            );

            List<Order> list = orderService.lambdaQuery()
                    .eq(Order::getMdId, dept_md.getId())
//                    .eq(Order::getState, OrderState.INIT)
                    .isNull(Order::getYsTime)
                    .ge(Order::getPlainTime, lastWeekStart)  // 直接传日期对象
                    .le(Order::getPlainTime, nextWeekStart)
                    .in(Order::getType, OrderType.YS, OrderType.PICK)
                    .list();


            list.forEach(order -> {
                if (order.getType() == OrderType.PICK) {
                    order.setType_str("领料单");
                }

                List<OrderItem> list_items = orderItemService.lambdaQuery().eq(OrderItem::getOrderId, order.getId()).list();

                //考虑多单位---单位转换
                BigDecimal order_money_total = new BigDecimal("0");
                for (OrderItem item : list_items) {
                    BigDecimal item_sum = item.getBaseOrderCount().multiply(item.getBasePrice());
                    order_money_total = order_money_total.add(item_sum);
                    //给单位做了分组----那么下面就不需要了
//                    if (item.isMultiUnit()){
//                        orderItemService.addMultiUnitAttr(item);
//                    }
                }
                //动态计算金额
                String totalMoney = order_money_total.setScale(1, RoundingMode.DOWN).toPlainString();
                //价格修改----由订货价格----->推断------>验收价格---修改价格
                order.setSum(totalMoney);
                order.setList_items(list_items);
            });
            return Result.success(list);

        }

    }


    /**
     * 验收单据回收------------------门店或者配送中心---只有门店
     * 补货单时,移动端已累加
     */
    @PostMapping("pushOrder")
    @Transactional(rollbackFor = Exception.class)
    public Result pushOrder(@RequestParam("uid") int uid, @RequestBody Order order) {

        boolean temp_close = order.isTemp_close();
        Order order_ys_local = orderService.getById(order.getId());
        String curr_date_time = DateUtils.get_hms2();
        //1.更新详单
        for (OrderItem item : order.getList_items()) {

            //1.验收单进行更新
            BigDecimal actual_sum = new BigDecimal(item.getActualCount()).multiply(new BigDecimal(item.getActualPrice()));


            BigDecimal baseActualCount = unitCheckUtils.getBaseActualCountByOrderItem(item);
            item.setBaseActualCount(baseActualCount);

            //1.只有一个单位--那么实收就是主数量
//            if (item_local.getUnit().equals(item_local.getBaseUnitName())){
//                System.out.println("11111111111111");
//                item.setBaseActualCount(new BigDecimal(item.getActualCount()));
//            }else{
//                //可能有多个单位---下单的单位和主单位不一样
//                //2.既要重量,又要数量----白条:斤/kg/头
//                if (item_local.isMultiUnit()){
//                    //即使是多计量---下单是kg--那么这里是需要计算比例的
//                    System.out.println("2222222222222222222");
//                     if (unitCheckUtils.isWeightType(item_local.getUnit())){ //下单是kg---主单位是斤---那么这里就需要查找比例--计算后再设置
//                         GoodsUnit goodsUnit = goodsUnitService.findUnitByUnitName(item_local.getGoodsId(), item_local.getUnit());
//                         if (goodsUnit != null){
//                             System.out.println("333333333333333333");
//                             //计算实收量
//                             BigDecimal baseActualCount = goodsUnit.getRatio().multiply(new BigDecimal(item.getActualCount()));
//                             item.setBaseActualCount(baseActualCount);
//                         }else{ //找不到比例--就按照1来处理
//                             System.out.println("4444444444444444444");
//
//                             item.setBaseActualCount(new BigDecimal(item.getActualCount()));
//                         }
//                     }else{ //下单是1头----电子秤验收那里--是依据主单位进行称重的---所以这里直接用实收就可以
//                         item.setBaseActualCount(new BigDecimal(item.getActualCount()));
//                     }
//                }else{
//                    //3.不是既要重量又要数量---但是下单的单位和主单位还不一样---那么就是: 斤/kg ;  个/件的关系
//                    //此种情况下---actualCount就是对应着下单的单位---所以需要找出比例来
//                    GoodsUnit goodsUnit = goodsUnitService.findUnitByUnitName(item_local.getGoodsId(), item_local.getUnit());
//                    if (goodsUnit != null){
//                        System.out.println("333333333333333333");
//                        //计算实收量
//                        BigDecimal baseActualCount = goodsUnit.getRatio().multiply(new BigDecimal(item.getActualCount()));
//                        item.setBaseActualCount(baseActualCount);
//                    }else{ //找不到比例--就按照1来处理
//                        item.setBaseActualCount(new BigDecimal(item.getActualCount()));
//                    }
//                }
//
//            }


            //金额---不好
            orderItemService.lambdaUpdate()
                    .eq(OrderItem::getId, item.getId())
                    .set(OrderItem::getUpdateTime, item.getUpdateTime())
                    .set(OrderItem::getImage64, item.getImage64())
                    .set(OrderItem::getMoney, actual_sum)
                    .set(OrderItem::getBaseActualCount, item.getBaseActualCount())//实收主计量--需要同步
//                    .set(OrderItem::getState, OrderItemState.WEIGHTBACKDJ)
                    .set(OrderItem::getYsTime, item.getYsTime())
                    .set(OrderItem::getActualCount, item.getActualCount())
                    .set(OrderItem::getWeightCount, item.getWeightCount())
                    .set(OrderItem::getActualPrice, item.getActualPrice())
                    .update();


            //2. 原始单据中详单，订单进行更新
//            if (StrUtil.isNotEmpty(item.getSubids())) {
//                String[] list_oi_ids = item.getSubids().split(",");
//                for (String oi_id : list_oi_ids) {
//                    OrderItem item_orign = orderItemService.getById(oi_id);
//                    orderItemService.update(new UpdateWrapper<OrderItem>()
//                            .eq("id", item_orign.getId())
//                            .set("state", OrderItemState.WEIGHTBACKDJ)
//                    );
//                    //3.校验他所在的单据是否可以整单关闭了
//                    List<OrderItem> list_items_origin = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", item_orign.getOrderId()));
//                    if (list_items_origin.stream().allMatch(item_origin -> item_origin.getState() == OrderItemState.WEIGHTBACKDJ)) {
//                        orderService.update(new UpdateWrapper<Order>().eq("id", item_orign.getOrderId()).set("state", OrderState.WEIGHTBACKDJ));
//                    }
//
//                }
//            }

            //3.给总部采购验收单进行反写----要是代送的话
            OrderItem item_local = orderItemService.getById(item.getId()); //需要里面的配送方式
            if (item_local.getDeliveryType() == DeliveryType.NOSETTING) {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return Result.error(item_local.getGoodsName() + ":总部未确认,请联系总部!");
            } else if (item_local.getDeliveryType() == DeliveryType.DAISONG) {
                Result result = orderItemPurchaseDetailService.reversePurchaseItemDetail(item_local);
                if (result.getCode() != ResultCode.SUCCESS.getCode()) {
                    TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                    return result;
                }

            }
        }
        ;
        //2.更新订单
        order_ys_local.setYsTime(curr_date_time);
//        if (temp_close) {//电子秤中补货功能
//            order_ys_local.setState(OrderState.WEIGHTBACKDJ);
//        }
        orderService.updateById(order_ys_local);


        //入库的功能需要在pc上手动来操作---不需要自动入库的
        //内部调用---同一事务内--修改可见--是能查到已更改但未提交的数据的
//        List<OrderItem> list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
//                .eq(OrderItem::getOrderId, order_ys_local.getId()));
//        order_ys_local.setList_items(list_items);
//        new Thread(() -> {
//            int roleType = roleService.getRoleTypeByUid(uid);
//            if (roleType == RoleType.MD || roleType == RoleType.DK) { //厨师长,档口订货员
////                if (order.getType() == OrderType.CGYS) {//门店的采购验收
//                if (order.getType() == OrderType.YS) {//门店的采购验收
//                    //如果有结算关系---才会入门店仓库
//                    if (order_ys_local.isMd2ZbSettleFlag()) {
//                        orderRukuService.saveMdYsRukuOrder(order_ys_local);
//                    }
//                } else if (order.getType() == OrderType.PICK) { //门店的领料单
//                    orderChukuService.saveMdPickChuKuOrder(order_ys_local);
//                }
//            }
////            else if (roleType == RoleType.PSZX) { //配送中心
////                if (order.getType() == OrderType.CGYS) {//门店的采购验收---配送中心没开放
////                    orderRukuService.savePszxYsRukuOrder(order_local);
////                }
////            }
//        }).start();


        return Result.success();
    }

    @PostMapping("pushOrderZb")
    @Transactional(rollbackFor = Exception.class)
    public Result pushOrderZb(@RequestParam("uid") int uid, @RequestBody OrdersPurchase order) {
        //1.获取本地order
//        OrdersPurchase order_local = ordersPurchaseService.getById(order.getId());
        for (OrderItemPurchase item : order.getList_items()) {
            //2.获取本地的
//            OrderItemPurchase item_local = orderItemPurchaseService.getById(item.getId());
            //3.进行更新
            boolean update = orderItemPurchaseService.lambdaUpdate()
                    .eq(OrderItemPurchase::getId, item.getId())
                    .set(OrderItemPurchase::getYsCount, item.getYsCount())
                    .set(OrderItemPurchase::getYsPrice, item.getYsPrice())
                    .set(OrderItemPurchase::getYsSum, item.getYsSum())
                    .set(OrderItemPurchase::getYsTime, item.getYsTime())
                    .update();
        }
        //4.更新订单
        boolean update = ordersPurchaseService.lambdaUpdate()
                .eq(OrdersPurchase::getId, order.getId())
                .set(OrdersPurchase::getYsCount, order.getList_items().size())
                .set(OrdersPurchase::getYsSum, order.getYsSum())
                .set(OrdersPurchase::getYsTime, DateUtils.get_hms2())
                .update();

        return Result.success();
    }

    @PostMapping("pushOrderZb2")
    @Transactional(rollbackFor = Exception.class)
    public Result pushOrderZb2(@RequestBody OrderPlugBean order) {
        //1.如果是采购单
        if (order.getType() == 1) {
            //查找本地的---是采购验收单
            //进行更新---采购验收单
            boolean update = ordersPurchaseService.lambdaUpdate()
                    .eq(OrdersPurchase::getId, order.getOtherkey())
                    .set(OrdersPurchase::getYsCount, order.getItems().size())
                    .set(OrdersPurchase::getYsSum, order.getMoney())
                    .set(OrdersPurchase::getYsTime, DateUtils.get_hms2())
                    .update();
            //更新采购详单
            for (OrderPlugBean.ItemBean item : order.getItems()) {
                //更新详单
                boolean update1 = orderItemPurchaseService.lambdaUpdate()
                        .eq(OrderItemPurchase::getId, item.getOtherkey())
                        .set(OrderItemPurchase::getYsCount, item.getActualCount())
                        .set(OrderItemPurchase::getYsPrice, item.getPrice())
                        .set(OrderItemPurchase::getYsSum, item.getMoney())
                        .set(OrderItemPurchase::getYsTime, item.getReceiveDate())
                        .update();
            }

        } else if (order.getType() == 2) { //销售单

            //此逻辑对应----SaleMrpController中的generateInvOutOrder方法

            //销售单---是要直接生成销售出库单的
            OrdersSale order_sale_local = ordersSaleService.getById(order.getOtherkey());

            Integer enterpriseId = order_sale_local.getEnterpriseId();
            List<Integer> list_deptIds = deptService.getDeptIdsByTypes(enterpriseId, DeptType.PSZX, DeptType.ProcessingCenter);

            //1.构建销售出库单
            OrdersSaleOutinv order_out = new OrdersSaleOutinv();
            order_out.setDbilldate(new Date());
            order_out.setCode("IO-" + DateUtils.get_hms() + order_sale_local.getId());
            order_out.setSum(order.getMoney());
            order_out.setCount(new BigDecimal(order.getItems().size()));
            order_out.setCountTotal((long) order.getItems().size());
//            order_out.setOrderSaleIds(order_sale_local.getId() + "");
//            order_out.setOrderSaleCodes(order_sale_local.getCode());

            order_out.setOrderSaleId(order_sale_local.getId());
            order_out.setOrderSaleCode(order_sale_local.getCode());


            //设置客户
            order_out.setCustomerId(order_sale_local.getCustomerId());
            order_out.setSettleCustomerId(order_sale_local.getSettleCustomerId());//结算单位
            order_out.setSettleCustomerName(order_sale_local.getSettleCustomerName());//结算单位
            order_out.setEnterpriseId(order_sale_local.getEnterpriseId());//手动设置
            order_out.setCustomerName(order_sale_local.getCustomerName());
            ordersSaleOutinvService.save(order_out);

            //2.构建详单
            for (OrderPlugBean.ItemBean item : order.getItems()) {
                //a.查找本地销售详单
                OrderItemSale item_sale_local = orderItemSaleService.getById(item.getOtherkey());

                //b.获取他所在的仓库
                InventoryItems inventory_item = null;
                Inventory inventory;
                BigDecimal inventoryCount = BigDecimal.ZERO;

                List<InventoryItems> list_inventory_items = inventoryItemsService.getByGoodsAndDeptIds(item_sale_local.getGoodsId(), list_deptIds);
                if (list_inventory_items.isEmpty()) {
                    TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                    return Result.error(item.getFoodName() + ": 没有找到对应的仓库");
                } else {
                    //c.获取对应的仓库和仓库详单
                    inventory_item = list_inventory_items.get(0);
                    inventoryCount = new BigDecimal(inventory_item.getCount());
                    //查看库存是否够--不够的话--进行拦截
                    if (inventoryCount.compareTo(new BigDecimal(item.getActualCount())) < 0) {
                        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                        return Result.error(item.getFoodName() + ": 库存不够");
                    } else {
                        inventory = inventoryService.getById(inventory_item.getInventoryId());
                    }
                }


                OrderItemSaleOut itemout = new OrderItemSaleOut();
                itemout.setGoodsName(item_sale_local.getGoodsName());
                itemout.setGoodsId(item_sale_local.getGoodsId());
                itemout.setGoodsSpec(item_sale_local.getGoodsSpec());
                itemout.setGoodsUnit(item_sale_local.getGoodsUnit());
                itemout.setOrderCount(item_sale_local.getOrderCount());//销售量---
                itemout.setPrice(new BigDecimal(item.getPrice()));//价格
                itemout.setDeliveryDate(DateUtils.string2date(item.getReceiveDate()));//交货日期
                itemout.setMaterialTypes(item_sale_local.getMaterialTypes());//物料属性
                itemout.setSn(item_sale_local.isSn());//是否是序列
                //设置金额
                itemout.setSum(new BigDecimal(item.getMoney()));
                itemout.setInvOutCount(new BigDecimal(item.getActualCount()));//出库量

                //仓库信息--有问题--哪个仓库呢????
                itemout.setInventoryId(inventory.getId());
                itemout.setInventoryName(inventory_item.getInventoryName());

                //关联关系
                itemout.setSaleType(item_sale_local.getSaleType());
                itemout.setTempId(item_sale_local.getTempId());
                itemout.setTempPid(item_sale_local.getTempPid());
                //关联关系
                itemout.setOrderId(order_out.getId());
                itemout.setSaleItemId(item_sale_local.getId());//关联销售详单
                //保存详单
                orderItemSaleinvoutService.save(itemout);


                //更新仓库数据----
                //计算并更新库存量
                BigDecimal count_inventory_remain = inventoryCount.subtract(new BigDecimal(item.getActualCount()));
                inventoryItemsService.lambdaUpdate()
                        .set(InventoryItems::getCount, count_inventory_remain.toPlainString())
                        .eq(InventoryItems::getId, inventory_item.getId())
                        .update();
                //给出库详单上增加动态的库存量
                orderItemSaleinvoutService.lambdaUpdate()
//                            .set(OrderItemSaleOut::getInventoryCount, count_inventory_remain.toPlainString())
                        .set(OrderItemSaleOut::getInventoryCount, inventory_item.getCount())
                        .eq(OrderItemSaleOut::getId, itemout.getId())
                        .update();

                //d.增加流水记录
                inventoryFlowService.saveBySaleOutItem(order_out, itemout, inventory_item);

                //e.销售详单进行更新
                item_sale_local.setOutInvTotalCount(new BigDecimal(item.getActualCount()));
                item_sale_local.setOutInvClosed(true);
                item_sale_local.setPurchaseState(OrderSaleState.PURCHASE_ALL_OUT_STORE);
                boolean b = orderItemSaleService.updateById(item_sale_local);

                //f.占用量进行扣减---对应的门店详单--反写配送方式
                item_sale_local.setSuggestInvOutCount(new BigDecimal(item.getActualCount()));
                inventoryZyService.subZyCountBySaleOutInv(item_sale_local);
                //已经完成出库----那么如果门店的配送方式还没有配置----那么就可以回写了
                if (item_sale_local.getFromOrderItemId() != null) {
                    orderItemService.lambdaUpdate()
                            .eq(OrderItem::getId, item_sale_local.getFromOrderItemId())
                            .eq(OrderItem::getDeliveryType, DeliveryType.NOSETTING)
                            .set(OrderItem::getDeliveryType, DeliveryType.ZHISONG)
                            .update();
                }
            }


            //3.销售订单进行更新
            boolean update = ordersSaleService.lambdaUpdate()
                    .set(OrdersSale::getFinalInvOutTime, new Date())
                    .set(OrdersSale::isAllToChuku, true)//全部出库了
                    .set(OrdersSale::getExecuteState, OrderExecuteState.executed)//设置状态
                    .eq(OrdersSale::getId, order.getOtherkey()).update();
//            //4.销售详单进行更新
//            for (OrderPlugBean.ItemBean item : order.getItems()) {
//                //查找本地
//                boolean update1 = orderItemSaleService.lambdaUpdate()
//                        .set(OrderItemSale::getOutInvTotalCount, item.getActualCount())
//                        .eq(OrderItemSale::getId, item.getOtherkey())
//                        .set(OrderItemSale::isOutInvClosed, true)
//                        .set(OrderItemSale::getPurchaseState, OrderSaleState.PURCHASE_ALL_OUT_STORE)//采购状态
//                        .update();
//            }
//            //5.占用量进行扣减---对应的门店详单--反写配送方式

        }
        return Result.success();
    }
}
















