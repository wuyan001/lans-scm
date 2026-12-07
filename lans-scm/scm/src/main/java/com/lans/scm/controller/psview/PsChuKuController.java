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

@RequestMapping("/psview/chuku")
@RestController
public class PsChuKuController {
    @Autowired
    SupplierService supplierService;
    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    DeptService deptService;
    @Autowired
    OrderChukuService orderChukuService;
    @Autowired
    OrderItemChukuService orderItemChukuService;
    @Autowired
    OrderItemFjService orderItemFjService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    InventoryService inventoryService;


    /**
     * 混合式数据构成
     */
    @GetMapping("/list_md_chuku")
    public Result list_md_chuku(String plainTime) {
//        //1.获取当天已有的出库单
//        List<OrderChuku> list_chuku = orderChukuService.list(new LambdaQueryWrapper<OrderChuku>().like(OrderChuku::getPlainTime, plainTime));
//        List<Integer> list_orderId_chuku = list_chuku.stream().map(OrderChuku::getOrderId).toList();


        //获取配送中心
        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());

        //获取门店未完成出库的验收单----仓配的才可以--直送的
        List<Order> list = orderService.list(new LambdaQueryWrapper<Order>()
                .eq(Order::getType, OrderType.CGYS)
//                .notIn(Order::getId, list_orderId_chuku)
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

            //获取出库进度
            List<Long> list_itemIds = list_items.stream().map(OrderItem::getId).toList();
            long count_chuku = orderItemChukuService.count(new LambdaQueryWrapper<OrderItemChuku>()
                    .in(OrderItemChuku::getOrderItemId, list_itemIds));
            order.setCountChuKu(count_chuku);
        });

        return Result.success(list);
    }

    @GetMapping("/getByYsOrderId")
    public Result getByYsOrderId(int ysOrderId) {

        Order order = orderService.getById(ysOrderId);

        //出库时，就需要获取分拣单上的数量了---获取仓配的
        List<OrderItem> list_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, ysOrderId)
                .eq(OrderItem::getGoodsSource, GoodsSourceType.WAREHOUSE)
        );
        //获取配送中心机构
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);
        list_items.forEach(orderItem -> {
            OrderItemChuku item_chuku = orderItemChukuService.getOneOpt(new LambdaQueryWrapper<OrderItemChuku>().eq(OrderItemChuku::getOrderItemId, orderItem.getId())).orElse(null);
            OrderItemFj item_fenjian = orderItemFjService.getOneOpt(new LambdaQueryWrapper<OrderItemFj>().eq(OrderItemFj::getOrderItemId, orderItem.getId())).orElse(null);

            InventoryItems item_inventory = inventoryItemsService.getOneOpt(new LambdaQueryWrapper<InventoryItems>()
                    .eq(InventoryItems::getGoodsId, orderItem.getGoodsId())
                    .eq(InventoryItems::getDeptId, dept_pszx.getId())
            ).orElse(null);
            orderItem.setItemFj(item_fenjian);
            orderItem.setItemChuku(item_chuku);
            orderItem.setInventoryItems(item_inventory);
        });
        order.setList_items(list_items);
        return Result.success(order);
    }


    @PostMapping("/saveMdYsChuKuOrder")
    @Transactional(rollbackFor = Exception.class)
    public Result saveMdYsChuKuOrder(@RequestBody Order order){
        //当前登陆人是厨师长--所以是有各种信息的
        User user = LansTools.getUser();
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);

        String code = "OBDMDP"+ DateUtils.get_hms()+user.getId();
        //创建出库单
        OrderChuku orderChuku =  new OrderChuku();
        orderChuku.setOrderId(order.getId());
        orderChuku.setCode(code);
        orderChuku.setUid(user.getId());
        orderChuku.setDeptId(dept_pszx.getId());
        orderChuku.setUname(user.getNickname());
        orderChuku.setCount(order.getCount());
        orderChuku.setPs("门店采购出库");
        orderChuku.setPlainTime(order.getPlainTime());
        orderChukuService.save(orderChuku);


        //必须是都有分拣，都有库存的
        List<OrderItem> list_items = order.getList_items();
        for (OrderItem item : list_items) {
            //创建出库详单
            OrderItemChuku itemChuku =  new OrderItemChuku();
            itemChuku.setOrderId(orderChuku.getId());
            itemChuku.setOrderItemId(item.getId());


            OrderItemFj itemFj = item.getItemFj();
            //使用新的查询的库存
            InventoryItems inventoryItems = item.getInventoryItems();
            Inventory inventory = null;
            if (inventoryItems == null){ //仓库中没有---就新建
                //每个机构肯定至少有一个仓库
                 inventory = inventoryService.list(new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeptId, dept_pszx.getId())).get(0);

                inventoryItems = new InventoryItems();
                inventoryItems.setInventoryId(inventory.getId()); //这个是肯定有的
                inventoryItems.setGoodsId(Long.valueOf(item.getGoodsId()));
                inventoryItems.setDeptId(dept_pszx.getId());
                inventoryItems.setCount("0");
                inventoryItems.setEnterpriseId(order.getEnterpriseId());
                inventoryItems.setCostPrice("0");
            }else{ //如果有就使用自己本身的库
                inventory = inventoryService.getById(inventoryItems.getInventoryId());
            }

            //出库量
            itemChuku.setCount(itemFj.getFjCount());
            itemChuku.setGoodsId(item.getGoodsId());

            //使用此时服务器上的仓库数据
//            Inventory inventory = inventoryService.getById(inventoryItems_upload.getInventoryId());
//            InventoryItems inventoryItems = inventoryItemsService.getById(item.getInventoryItems());
//            if (inventoryItems == null){ //仓库中没有---就新建
//                inventoryItems = new InventoryItems();
//                inventoryItems.setInventoryId(inventory.getId());
//                inventoryItems.setGoodsId(Long.valueOf(item.getGoodsId()));
//                inventoryItems.setDeptId(dept_pszx.getId());
//                inventoryItems.setCount("0");
//                inventoryItems.setUpdateUid(user.getId());
//                inventoryItems.setEnterpriseId(order.getEnterpriseId());
//                inventoryItems.setCostPrice("0");
//            }
            itemChuku.setInventoryId(inventoryItems.getInventoryId());
            itemChuku.setInventoryName(inventory.getInventoryName());
            //计算剩余量---允许负数
            double remaion_count = new BigDecimal(inventoryItems.getCount()).subtract(new BigDecimal(itemFj.getFjCount())).doubleValue();
//            if (remaion_count < 0){
//                throw new RuntimeException("库存不足");
//            }

            //仓库数量更新
//            itemChuku.setTempStoreCount(remaion_count+"");
            inventoryItems.setCount(remaion_count+"");


            inventoryItemsService.saveOrUpdate(inventoryItems);
            orderItemChukuService.save(itemChuku);

        };

        //完成出库---更新旧的验收单上的状态
//        order.setShipped(true);
        order.setOrderChukuId(orderChuku.getId());
        orderService.updateById(order);

        return  Result.success();


    }
}

































