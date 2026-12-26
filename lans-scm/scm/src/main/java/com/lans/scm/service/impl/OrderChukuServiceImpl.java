package com.lans.scm.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.*;
import com.lans.scm.common.InventoryFlowType;
import com.lans.scm.common.OrderState;
import com.lans.scm.common.OrderType;
import com.lans.scm.service.*;
import com.lans.scm.mapper.OrderschukuMapper;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Date;

/**
* @author HP
* @description 针对表【orderschuku】的数据库操作Service实现
* @createDate 2025-01-04 10:07:17
*/
@Service
public class OrderChukuServiceImpl extends ServiceImpl<OrderschukuMapper, OrderChuku>
    implements OrderChukuService {
    @Autowired
    InventoryService inventoryService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    OrderItemChukuService orderItemChukuService;
    @Autowired
    OrderService orderService;
    @Autowired
    InventoryFlowService inventoryFlowService;
    @Autowired
    UserService userService;
    @Autowired
    DeptService deptService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    OrdersPickService ordersPickService;
    @Autowired
    OrderItemPickService orderItemPickService;

    @Override
    public void saveMdPickChuKuOrder(OrdersPick order) {
        User user = userService.getById(order.getUid());
        long mdId = order.getMdId();

        String code = "CKMDLL" + DateUtils.get_hms() + order.getUid();
        String ps = "门店领料出库";
        //创建出库单
        OrderChuku orderChuku = new OrderChuku();
        orderChuku.setOrderId(order.getId());
        orderChuku.setCode(code);
        orderChuku.setUid(user.getId());
        orderChuku.setDeptId((int) mdId);
        orderChuku.setUname(user.getNickname());
        orderChuku.setCount(order.getCount());
        orderChuku.setType(InventoryFlowType.PICK);
        orderChuku.setPs(ps);
        save(orderChuku);

        //查询门店的仓库
        //使用此时服务器上的仓库数据---门店肯定有一个仓库了
        Inventory inventory = inventoryService.getOne(new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeptId, mdId));
        for (OrderItemPick item : order.getList_items()) {
            //实收量---出库弹窗可修改,未填则默认取申请量
            String actualCount = StrUtil.isEmptyIfStr(item.getActualCount()) ? item.getOrderCount() : item.getActualCount();
            item.setActualCount(actualCount);
            //取仓库当前成本价作为出库成本(领料单不管理价格)
            InventoryItems inventoryItem = inventoryItemsService.getByGoodsId2(item.getGoodsId(), (int) mdId);
            if (inventoryItem == null) {
                throw new RuntimeException("仓库中没有找到:" + item.getGoodsName() + ",无法出库");
            }
            //出库详单---orderItemId 指向 order_item_pick.id
            OrderItemChuku itemChuku = new OrderItemChuku();
            itemChuku.setOrderId(orderChuku.getId());
            itemChuku.setOrderItemId(item.getId());
            itemChuku.setGoodsId(item.getGoodsId());
            itemChuku.setGoodsName(item.getGoodsName());
            itemChuku.setGoodsSpec(item.getGoodsSpec());
            itemChuku.setGoodsUnit(item.getUnit());
            itemChuku.setGoodsPrice(inventoryItem.getCostPrice());
            itemChuku.setCount(actualCount);
            itemChuku.setPlainCount(item.getOrderCount());
            //仓库
            itemChuku.setInventoryId(inventory.getId());
            itemChuku.setInventoryName(inventory.getInventoryName());
            orderItemChukuService.save(itemChuku);
            //仓库与流水---流水 itemId 指向 order_item_pick.id
            inventoryItemsService.updateCountByMdPick(mdId, itemChuku, item.getId());
        }

        //更改领料单的状态与关联关系
        ordersPickService.lambdaUpdate()
                .set(OrdersPick::getState, OrderState.END)
                .set(OrdersPick::getOrderChukuId, orderChuku.getId())
                .eq(OrdersPick::getId, order.getId()).update();

        //回写详单实收量与更新时间
        for (OrderItemPick item : order.getList_items()) {
            orderItemPickService.lambdaUpdate()
                    .eq(OrderItemPick::getId, item.getId())
                    .set(OrderItemPick::getActualCount, item.getActualCount())
                    .set(OrderItemPick::getUpdateTime, new Date())
                    .update();
        }
    }

    @Override
    public void saveMdTuiHuoChuKuOrder(OrdersReturn order) {
        String code = "CKMDTH" + DateUtils.get_hms() + order.getUid();
        String ps = "门店退货出库";
        long mdId = order.getDeptId();
        //创建出库单
        OrderChuku orderChuku = new OrderChuku();
        orderChuku.setOrderId(order.getId());
        orderChuku.setCode(code);
        orderChuku.setUid(order.getUid());
        orderChuku.setDeptId((int) mdId);
        orderChuku.setUname(order.getUserName());
        orderChuku.setCount(order.getCount()+"");
        orderChuku.setType(InventoryFlowType.TUIHUO);
        orderChuku.setPs(ps);
        save(orderChuku);
        Inventory inventory = inventoryService.getOne(new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeptId, mdId));
        for (OrderItemReturn item : order.getList_items()) {
            //出库详单
            OrderItemChuku itemChuku = new OrderItemChuku();
            itemChuku.setOrderId(orderChuku.getId());
            itemChuku.setOrderItemId(item.getId());
            itemChuku.setGoodsId(item.getGoodsId());
            itemChuku.setGoodsName(item.getGoodsName());
            itemChuku.setGoodsSpec(item.getGoodsSpec());
            itemChuku.setGoodsUnit(item.getGoodsUnit());
            itemChuku.setGoodsPrice(item.getPrice());
            itemChuku.setCount(item.getCount());
            itemChuku.setPlainCount(item.getCount());
            //仓库
            itemChuku.setInventoryId(inventory.getId());
            itemChuku.setInventoryName(inventory.getInventoryName());
            orderItemChukuService.save(itemChuku);
            //仓库与流水
            inventoryItemsService.updateCountByMdTuiHuo(mdId, item);
        }
    }



    //日配的--自动完成出库
    @Override
    public void saveMdAutoChukuOrder(Order order) {
        User user = userService.getById(order.getUid());
        long  mdId = order.getMdId();
        String code = "automdck"+ DateUtils.get_hms();
        //创建出库单
        OrderChuku orderChuku =  new OrderChuku();
        orderChuku.setOrderId(order.getId());
        orderChuku.setCode(code);
        orderChuku.setUid(user.getId());
        orderChuku.setDeptId((int) mdId);
        orderChuku.setOutboundTime(DateUtils.get_hms());//出库时间
        orderChuku.setUname(user.getNickname());
        orderChuku.setCount(order.getList_items_daycare().size()+"");
        orderChuku.setPs("门店直耗自动出库");
        orderChuku.setType(InventoryFlowType.DayilCareChuku);
        orderChuku.setPlainTime(order.getPlainTime());
        save(orderChuku);

        //使用此时服务器上的仓库数据---门店肯定有一个仓库了
        Inventory inventory = inventoryService.getOne(new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeptId, mdId));
        order.getList_items_daycare().forEach(item -> {
            //创建出库详单
            OrderItemChuku itemChuku =  new OrderItemChuku();
            itemChuku.setOrderId(orderChuku.getId());
            itemChuku.setOrderItemId(item.getId());

            itemChuku.setGoodsId(item.getGoodsId());
            itemChuku.setCount(item.getActualCount());
            itemChuku.setPlainCount(item.getActualCount());
            itemChuku.setGoodsName(item.getGoodsName());
            itemChuku.setGoodsSpec(item.getGoodsSpec());
            itemChuku.setGoodsUnit(item.getUnitWeight());
            itemChuku.setGoodsPrice(item.getActualPrice());

            itemChuku.setInventoryName(inventory.getInventoryName());
            itemChuku.setInventoryId(inventory.getId());

            orderItemChukuService.save(itemChuku);
            //修改库存与流水
            inventoryItemsService.updateCountByMdYsAutoChuKu(mdId, itemChuku);
        });
    }


}




