package com.lans.scm.controller.psview;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.OrderType;
import com.lans.scm.common.GoodsSourceType;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RequestMapping("/psview/del")
@RestController
public class MdDelOrderController {
    @Autowired
    SupplierService supplierService;
    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    DeptService deptService;
    @Autowired
    OrderDelService orderDelService;
    @Autowired
    OrderItemDelService orderItemDelService;
    @Autowired
    OrderItemFjService orderItemFjService;

    @GetMapping("/list_md_del")
    public Result list_md_del(String plainTime) {

        //获取配送中心
        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());


        //获取门店未完成出库的验收单----仓配的才可以--直送的
        List<Order> list = orderService.list(new LambdaQueryWrapper<Order>()
                .eq(Order::getType, OrderType.CGYS)
                .eq(Order::getSupplierId, supplier_pszx.getId())
                .eq(Order::getSupplierId2, supplier_pszx.getId()) //supplierId=0是仓配的--否则就是其他供应商了
                .like(Order::getPlainTime, plainTime));

        //派送单
        list.forEach(order -> {
            List<OrderItem> list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()));
            order.setCount(list_items.size() + "");
            BigDecimal orderSum = OrderUtils.getOrderSum(list_items);
            order.setSum(orderSum.toPlainString());

            Dept dept = deptService.getById(order.getMdId());
            order.setMdName(dept.getDeptName());
            order.setLinkman(dept.getManager());
            order.setLikmanmobile(dept.getPhone());

        });

        return Result.success(list);
    }

    @GetMapping("/getByYsOrderId")
    public Result getByYsOrderId(int ysOrderId) {
        //获取配送中心
        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());
        Order order = orderService.getById(ysOrderId);

        //派送的只获配送中心--直送的
        List<OrderItem> list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, ysOrderId)
                .eq(OrderItem::getSupplierId, supplier_pszx.getId())
                .eq(OrderItem::getSupplierId2, supplier_pszx.getId())
                .eq(OrderItem::getGoodsSource, GoodsSourceType.WAREHOUSE)
        );

        list_items.forEach(orderItem -> {

        });

        order.setList_items(list_items);
        return Result.success(order);
    }

    @PostMapping("/saveMdDelOrder")
    @Transactional(rollbackFor = Exception.class)
    public Result saveMdDelOrder(@RequestBody  Order order) {
        User user = LansTools.getUser();
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);


        String code = "DelMD"+ DateUtils.get_hms()+user.getId();
        //创建派送单
        OrderDel orderDel =  new OrderDel();
        orderDel.setOrderId(order.getId());
        orderDel.setCode(code);
        orderDel.setUid(user.getId());
        orderDel.setDeptId(dept_pszx.getId());
        orderDel.setUname(user.getNickname());
        orderDel.setCount(order.getCount());
        orderDel.setFlag("门店派送");
        orderDel.setPlainTime(order.getPlainTime());
        orderDelService.save(orderDel);


        List<OrderItem> list_items = order.getList_items();
        for (OrderItem item : list_items) {
            //创建派送单详单
            OrderItemDel itemDel =  new OrderItemDel();
            itemDel.setPid(orderDel.getId());
            itemDel.setOrderItemId(item.getId());
           //派送量，就是分拣量/出库量

            OrderItemFj orderItemFj = orderItemFjService.getOneOpt(new LambdaQueryWrapper<OrderItemFj>().eq(OrderItemFj::getOrderItemId, item.getId())).orElse(null);
            if (orderItemFj != null){
                itemDel.setPsCount(orderItemFj.getFjCount());
            }else{ //如果没有进行分拣--就使用订货量
                itemDel.setPsCount(item.getOrderCount());
            }

            itemDel.setUid(user.getId());
            itemDel.setUname(user.getNickname());
            itemDel.setGoodsId(item.getGoodsId());
           //派送价格--就是订货价格---先按订货价格走
            itemDel.setPsPrice(item.getGoodsPrice());
            orderItemDelService.save(itemDel);
        }

        //完成派送---更新旧的验收单上的状态
//        order.setDeled(true);
        orderService.updateById(order);

        return Result.success();
    }
}























