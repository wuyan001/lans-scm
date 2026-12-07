package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.*;
import com.lans.scm.common.InventoryFlowType;
import com.lans.scm.service.*;
import com.lans.scm.mapper.OrdersrukuMapper;
import com.lans.scm.util.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * @author HP
 * @description 针对表【ordersruku】的数据库操作Service实现
 * @createDate 2025-01-08 09:35:02
 */
@Service
public class OrderRukuServiceImpl extends ServiceImpl<OrdersrukuMapper, OrderRuku>
        implements OrderRukuService {
    @Autowired
    InventoryService inventoryService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    OrderItemRukuService orderItemRukuService;
    @Autowired
    OrderService orderService;
    @Autowired
    InventoryFlowService inventoryFlowService;
    @Autowired
    UserService userService;
    @Autowired
    OrderChukuService orderChukuService;

    @Override
    @Transactional
    public OrderRuku saveMdYsRukuOrder(Order order) {
        User user = userService.getById(order.getUid());



        long mdId = order.getMdId();

        String code = "RKMDYS" + DateUtils.get_hms();
        //创建入库单
        String ps = "门店验收入库";
        OrderRuku orderRuku = new OrderRuku();
        orderRuku.setOrderId(order.getId());
        orderRuku.setCode(code);
        orderRuku.setUid(user.getId());
        orderRuku.setInboundTime(DateUtils.get_hms2());//入库时间
        orderRuku.setDeptId(mdId);//用的是门店的id
        orderRuku.setUname(user.getNickname());
        orderRuku.setCount(order.getCount());
        orderRuku.setYsSum(order.getMoney());
        orderRuku.setPs(ps);

        orderRuku.setType(InventoryFlowType.YSRK);
        orderRuku.setPlainTime(order.getPlainTime());
        save(orderRuku);


        //先更改原单据上状态-----------------肯定会更改
        order.setOrderRukuId(orderRuku.getId());
        orderService.updateById(order);

        //查询门店的仓库
        //使用此时服务器上的仓库数据---门店肯定有一个仓库了
        Inventory inventory = inventoryService.getOne(new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeptId, mdId));
        for (OrderItem item : order.getList_items()) { //所有的详单都办理入库
            //1.入库详单
            OrderItemRuku itemRuku = new OrderItemRuku();
            itemRuku.setOrderId(orderRuku.getId());
            itemRuku.setOrderItemId(item.getId());
            itemRuku.setGoodsId(item.getGoodsId());
            itemRuku.setGoodsName(item.getGoodsName());
            itemRuku.setGoodsSpec(item.getGoodsSpec());
            itemRuku.setGoodsUnit(item.getUnitWeight());
            itemRuku.setYsSum(item.getMoney());//金额
            itemRuku.setGoodsPrice(item.getActualPrice());
            itemRuku.setCount(item.getActualCount());
            itemRuku.setPlainCount(item.getOrderCount());
            itemRuku.setDaycare(item.isDaycare());//临时标记是否是日配的---入库时候标记即可
           //仓库
            itemRuku.setInventoryId(inventory.getId());
            itemRuku.setInventoryName(inventory.getInventoryName());
            orderItemRukuService.save(itemRuku);
            inventoryItemsService.updateCountByMdYsRuKu(mdId, itemRuku);
        }

        //将订单中日配的取出来---自动完成出库操作
        List<OrderItem> list_item_daycare = order.getList_items().stream().filter(OrderItem::isDaycare).toList();
        if (!list_item_daycare.isEmpty()){
            order.setList_items_daycare(list_item_daycare);
            orderChukuService.saveMdAutoChukuOrder(order);
        }



        return  orderRuku;

    }

    @Override
    public void savePszxYsRukuOrder(Order order) {
        User user = userService.getById(order.getUid());

        //先更改原单据上状态-----------------肯定会更改
//        order.setInbound(false);
        orderService.updateById(order);

        long deptId = order.getDeptId();


        String code = "RKPSZXYS" + DateUtils.get_hms();
        //创建入库单
        String ps = "配送中心验收入库";
        OrderRuku orderRuku = new OrderRuku();
        orderRuku.setOrderId(order.getId());
        orderRuku.setCode(code);
        orderRuku.setUid(user.getId());
        orderRuku.setDeptId(deptId);//用的是门店的id
        orderRuku.setUname(user.getNickname());
        orderRuku.setCount(order.getCount());
        orderRuku.setPs(ps);
        orderRuku.setType(InventoryFlowType.YSRK);
        orderRuku.setPlainTime(order.getPlainTime());
        save(orderRuku);

        //查询配送中心的仓库
        //使用此时服务器上的仓库数据---配送中心是允许多个仓库的
//        Inventory inventory = inventoryService.getOne(new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeptId, deptId));
        for (OrderItem item : order.getList_items()) { //所有的详单都办理入库
            //1.入库详单
            OrderItemRuku itemRuku = new OrderItemRuku();
            itemRuku.setOrderId(orderRuku.getId());
            itemRuku.setOrderItemId(item.getId());
            itemRuku.setGoodsId(item.getGoodsId());
            itemRuku.setGoodsName(item.getGoodsName());
            itemRuku.setGoodsSpec(item.getGoodsSpec());
            itemRuku.setGoodsUnit(item.getUnitWeight());
            itemRuku.setGoodsPrice(item.getActualPrice());
            itemRuku.setCount(item.getActualCount()); //此处已有实收数量
            itemRuku.setPlainCount(item.getOrderCount());

//            itemRuku.setDaycare(item.isDaycare());//临时标记是否是日配的---入库时候标记即可--配送中心不需要这个
            //仓库---因为多仓库，还无法入库---与流水
//            itemRuku.setInventoryId(inventory.getId());
//            itemRuku.setInventoryName(inventory.getInventoryName());
            orderItemRukuService.save(itemRuku);
//            inventoryItemsService.updateCountByPszxYsRuKu(deptId, itemRuku);
        }
    }
}




