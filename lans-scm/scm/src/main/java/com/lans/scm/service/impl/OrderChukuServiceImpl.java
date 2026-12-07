package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.*;
import com.lans.scm.common.InventoryFlowType;
import com.lans.scm.common.OrderType;
import com.lans.scm.service.*;
import com.lans.scm.mapper.OrderschukuMapper;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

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

    @Override
    public void saveMdPickChuKuOrder(Order order) {
        User user = userService.getById(order.getUid());
        long mdId = order.getMdId();
        //完成出库---更新旧的验收单上的状态
//        order.setShipped(true);
//        orderService.updateById(order);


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
        orderChuku.setPlainTime(order.getPlainTime());
        save(orderChuku);

        //查询门店的仓库
        //使用此时服务器上的仓库数据---门店肯定有一个仓库了
        Inventory inventory = inventoryService.getOne(new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeptId, mdId));
        for (OrderItem item : order.getList_items()) {
            //出库详单
            OrderItemChuku itemChuku = new OrderItemChuku();
            itemChuku.setOrderId(orderChuku.getId());
            itemChuku.setOrderItemId(item.getId());
            itemChuku.setGoodsId(item.getGoodsId());
            itemChuku.setGoodsName(item.getGoodsName());
            itemChuku.setGoodsSpec(item.getGoodsSpec());
            itemChuku.setGoodsUnit(item.getUnitWeight());
            itemChuku.setGoodsPrice(item.getActualPrice());
            itemChuku.setCount(item.getActualCount());
            itemChuku.setPlainCount(item.getOrderCount());
            //仓库
            itemChuku.setInventoryId(inventory.getId());
            itemChuku.setInventoryName(inventory.getInventoryName());
            orderItemChukuService.save(itemChuku);
            //仓库与流水
            inventoryItemsService.updateCountByMdPick(mdId, itemChuku);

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

    /**
     * 配送中心---依据门店下的单--从仓库中出库
     * @param order
     */
    @Override
    public void savePsChuKuOrder(Order order) {
//        User user = userService.getById(order.getUid());

        //1.获取配送中心机构
        Dept dept_pszx = deptService.getPszxDept(order.getEnterpriseId());
//        long  mdId = order.getMdId();
        String code = "psautockfmd"+ DateUtils.get_hms();
        //创建出库单
        OrderChuku orderChuku =  new OrderChuku();
        orderChuku.setOrderId(order.getId());
        orderChuku.setCode(code);
//        orderChuku.setUid(user.getId());
        orderChuku.setDeptId(dept_pszx.getId()); //出库单是配送中心的
//        orderChuku.setOutboundTime(DateUtils.get_hms());//出库时间
//        orderChuku.setUname(user.getNickname());
        orderChuku.setCount(order.getCount()+"");
        orderChuku.setPs("门店下单配送中心生成出库");
        orderChuku.setType(InventoryFlowType.SALECHUKU);
        orderChuku.setPlainTime(order.getPlainTime());
        save(orderChuku);

        //p配送中心是多个仓库---这里无法确定具体哪个仓库
        order.getList_items().forEach(item -> {
            //创建出库详单
            OrderItemChuku itemChuku =  new OrderItemChuku();
            itemChuku.setOrderId(orderChuku.getId());
            itemChuku.setOrderItemId(item.getId());

            itemChuku.setGoodsId(item.getGoodsId());
            itemChuku.setGoodsName(item.getGoodsName());
            itemChuku.setGoodsSpec(item.getGoodsSpec());
            itemChuku.setGoodsUnit(item.getUnitWeight());
            itemChuku.setGoodsPrice(item.getGoodsPrice());
            itemChuku.setPlainCount(item.getOrderCount());
            itemChuku.setCount(item.getOrderCount());

//            itemChuku.setInventoryName(inventory.getInventoryName());
//            itemChuku.setInventoryId(inventory.getId());

            orderItemChukuService.save(itemChuku);
            //仓库---因为多仓库，还无法出库---与流水
//            //修改库存与流水
//            inventoryItemsService.updateCountByMdYsAutoChuKu(mdId, itemChuku);
        });
    }
}




