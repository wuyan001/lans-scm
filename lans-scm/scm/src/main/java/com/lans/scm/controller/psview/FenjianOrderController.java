package com.lans.scm.controller.psview;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.OrderType;
import com.lans.scm.common.GoodsSourceType;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderItemUtils;
import com.lans.scm.util.OrderUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RequestMapping("/psview/fenjian")
@RestController
public class FenjianOrderController {

    @Autowired
    OrderService orderService;
    @Autowired
    DeptService deptService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    OrderItemFjService orderItemFjService;
    @Autowired
    UserService userService;

    @GetMapping("/list_md_cp")
    public Result list_md_cp(String plainTime) {
        //获取配送中心
        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());

        //获取门店的验收单----仓配的才可以--直送的
        List<Order> list = orderService.list(new LambdaQueryWrapper<Order>()
                .eq(Order::getType, OrderType.CGYS)
                .eq(Order::getSupplierId, supplier_pszx.getId())
//                .eq(Order::getSupplierId2, 0) //supplierId=0是仓配的--否则就是其他供应商了
                .eq(Order::getSupplierId2, supplier_pszx.getId()) //supplierId=0是仓配的--否则就是其他供应商了
                .like(Order::getPlainTime, plainTime));

        list.forEach(order -> {
            List<OrderItem> list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()));
            order.setCount(list_items.size() + "");
            BigDecimal orderSum = OrderUtils.getOrderSum(list_items);
            order.setSum(orderSum.toPlainString());

            Dept dept = deptService.getById(order.getMdId());
            order.setMdName(dept.getDeptName());
            order.setLinkman(dept.getManager());
            order.setLikmanmobile(dept.getPhone());

            //获取分配进度
            List<Long> list_itemIds = list_items.stream().map(OrderItem::getId).toList();
            long match_progress = orderItemFjService.count(new LambdaQueryWrapper<OrderItemFj>().in(OrderItemFj::getOrderItemId, list_itemIds));
            order.setMatchProgressFj(match_progress + "/" + list_items.size());
        });
        return Result.success(list);
    }


    @GetMapping("/list_goods_cp")
    public Result list_goods_cp(String plainTime) {
        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());
        List<OrderItem> list_result = new ArrayList<>();

        //依据货品获取--仓配的才可以
        List<OrderItem> list = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderType, OrderType.CGYS)
                .eq(OrderItem::getSupplierId, supplier_pszx.getId())
                .eq(OrderItem::getSupplierId2, supplier_pszx.getId())
                .eq(OrderItem::getGoodsSource, GoodsSourceType.WAREHOUSE)
                .like(OrderItem::getPlainTime, plainTime));
        //需要进行合并
        Map<Integer, List<OrderItem>> map_goodsId_list = list.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));
        for (List<OrderItem> list_order_items : map_goodsId_list.values()) {
            OrderItem orderItem = list_order_items.get(0);
            //计算订货量
            BigDecimal bg_order_count = OrderItemUtils.getItemsOrderCountWithRatio(list_order_items);
            orderItem.setOrderCount(bg_order_count.toPlainString());

            //分拣匹配进度
            List<Long> list_itemIds = list_order_items.stream().map(OrderItem::getId).toList();
            long match_progress = orderItemFjService.count(new LambdaQueryWrapper<OrderItemFj>().in(OrderItemFj::getOrderItemId, list_itemIds));
            orderItem.setMatchProgressFj(match_progress + "/" + list_order_items.size());


            list_result.add(orderItem);

        }


        return Result.success(list_result);
    }



    @GetMapping("/list_fjuser_cp")
    public Result list_fjuser_cp(String plainTime) {

        List<OrderFj> list_result = new ArrayList<>();
        //按照分拣人来显示
        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());

        //依据货品获取--仓配的才可以
        List<OrderItem> list = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderType, OrderType.CGYS)
                .eq(OrderItem::getSupplierId, supplier_pszx.getId())
                .eq(OrderItem::getSupplierId2, supplier_pszx.getId())
                .eq(OrderItem::getGoodsSource, GoodsSourceType.WAREHOUSE)
                .like(OrderItem::getPlainTime, plainTime));

        //获取分拣信息
        list.forEach(item ->{
            OrderItemFj orderItemFj = orderItemFjService.getOneOpt(new LambdaQueryWrapper<OrderItemFj>().eq(OrderItemFj::getOrderItemId, item.getId())).orElse(null);
            if (orderItemFj != null){
                item.setFjUserId(orderItemFj.getUid());
                item.setFjId(orderItemFj.getPid());
            }
        });

        Map<Integer, List<OrderItem>> map_fjuid_list = list.stream().collect(Collectors.groupingBy(OrderItem::getFjUserId));
        map_fjuid_list.forEach((fjUserId, list_order_items) -> {
            //1.获取用户
            User user = userService.getById(fjUserId);
            if (user == null){
                user = new User();
                user.setNickname("未分配");
            }

            OrderFj bean =  new OrderFj();
            bean.setPlainTime(plainTime);
            bean.setUid(user.getId());
            bean.setUname(user.getNickname());
            bean.setList_items(list_order_items);
//            bean.setDeptId(user.getDeptId());

            //品种数
            bean.setCount(list_order_items.size()+"");
            //门店数
            long count_md = list_order_items.stream().map(OrderItem::getMdId).distinct().count();
            bean.setMdCount(count_md+"");
            //绑定进度
            long count_bind = list_order_items.stream().filter(item -> item.getFjId() > 0).count();
            bean.setBindCount(count_bind+"");

            list_result.add(bean);
        });

        return  Result.success(list_result);
    }





    @GetMapping("/queryOrderById")
    public Result queryOrderById(int orderId){
        //请求的是验收单中的---orderId是验收单的id
        Order order = orderService.getById(orderId);
        List<OrderItem> list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId));
        Dept dept_md = deptService.getById(order.getMdId());
        order.setMdName(dept_md.getDeptName());

        //分拣信息
        list_items.forEach(orderItem -> {
            OrderItemFj orderItemFj = orderItemFjService.getOneOpt(new LambdaQueryWrapper<OrderItemFj>().eq(OrderItemFj::getOrderItemId, orderItem.getId())).orElse(null);
            if (orderItemFj == null){
                orderItemFj = new OrderItemFj();
                orderItemFj.setOrderItemId(orderItem.getId());
            }
            orderItem.setFjInfo(orderItemFj);
        });


        //金额
        BigDecimal orderSum = OrderUtils.getOrderSum(list_items);
        order.setSum(orderSum.toPlainString());

        order.setList_items(list_items);

        return  Result.success(order);
    }


    @GetMapping("/getGoodsDetail")
    public Result getGoodsDetail(String plainTime,int goodsId){
        //获取验收单中的
        List<OrderItem> list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getGoodsId, goodsId)
                .eq(OrderItem::getOrderType, OrderType.CGYS)
                .like(OrderItem::getPlainTime, plainTime));



        //门店数
        long md_count = list_items.stream().map(OrderItem::getMdId).distinct().count();
        list_items.forEach(orderItem -> {
            orderItem.setMdCount(md_count+"");
            //门店信息
            Dept dept_md = deptService.getById(orderItem.getMdId());
            orderItem.setMdName(dept_md.getDeptName());
            orderItem.setMdLinkman(dept_md.getManager());
            orderItem.setMdLinMobile(dept_md.getPhone());

            //分拣信息
            OrderItemFj orderItemFj = orderItemFjService.getOneOpt(new LambdaQueryWrapper<OrderItemFj>().eq(OrderItemFj::getOrderItemId, orderItem.getId())).orElse(null);
            if (orderItemFj == null){
                orderItemFj = new OrderItemFj();
                orderItemFj.setOrderItemId(orderItem.getId());
            }
            orderItem.setFjInfo(orderItemFj);
        });

        return  Result.success(list_items);

    }
}























