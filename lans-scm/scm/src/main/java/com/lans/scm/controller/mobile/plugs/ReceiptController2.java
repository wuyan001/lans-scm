package com.lans.scm.controller.mobile.plugs;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeliveryType;
import com.lans.scm.common.OrderType;
import com.lans.scm.common.PurchaseType;
import com.lans.scm.common.RoleTags;
import com.lans.scm.json.mobile.UserInfoBean;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.Result;
import com.lans.scm.util.ResultCode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/plug/receipt2")
public class ReceiptController2 {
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
    OrderItemPurchaseService orderItemPurchaseService;
    @Autowired
    OrderItemPurchaseDetailService orderItemPurchaseDetailService;
    @Autowired
    private OrdersPurchaseService ordersPurchaseService;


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
            return Result.success(list_orders);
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
                //价格修改----由订货价格----->推断------>验收价格---修改价格
                //动态计算金额
                String totalMoney = orderItemService.calTotalMoney(list_items);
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
            orderItemService.lambdaUpdate()
                    .eq(OrderItem::getId, item.getId())
                    .set(OrderItem::getUpdateTime, item.getUpdateTime())
                    .set(OrderItem::getImage64, item.getImage64())
                    .set(OrderItem::getMoney,actual_sum)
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


}
















