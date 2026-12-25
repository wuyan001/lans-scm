package com.lans.scm.controller.mdview;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.*;
import com.lans.scm.json.mobile.OrderPojo;
import com.lans.scm.service.*;
import com.lans.scm.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RequestMapping("requestOrder")
@RestController
public class RequestOrderController {
    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    DeptService deptService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    CgTemplateItemService cgTemplateItemService;
    @Autowired
    private GoodsUnitService goodsUnitService;

    @GetMapping("/list")
    public Result list(int currentPage, int pageSize,LocalDate startDate, LocalDate endDate){
        LocalDate endDate2 = endDate.plusDays(1);
        //获取用户信息
        User user = LansTools.getUser();
        LambdaQueryWrapper<Order> eq = new LambdaQueryWrapper<Order>()
                .eq(Order::getMdId, user.getMdId())
                .eq(Order::getType, OrderType.SG)
                .between(Order::getCreateTime, startDate, endDate2)
                .orderByDesc(Order::getId);
        Page<Order> page = orderService.page(new Page<>(currentPage, pageSize), eq);


        page.getRecords().forEach(order -> {
            List<OrderItem> list = orderItemService.list(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()));
            BigDecimal orderSum = OrderUtils.getOrderSum(list);
            order.setSum(orderSum.toString());
        });
        return Result.success(page);
    }

    @GetMapping("/getOrderById")
    public  Result getOrderById(int orderId){
        Order order = orderService.getById(orderId);
        List<OrderItem> list = orderItemService.list(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId));
        BigDecimal orderSum = OrderUtils.getOrderSum(list);
        order.setSum(orderSum.toString());
        order.setList_items(list);
        list.forEach(item ->{
            BigDecimal bg_item_sum = OrderItemUtils.getItemOrderSumWithRatio(item);
            item.setSum(bg_item_sum.toString());
            if (item.getSupplierId() != 0){
                Supplier supplier = supplierService.getById(item.getSupplierId());
                if (supplier!=null){
                    item.setSupplierName(supplier.getSupplierName());
                }
            }

            //如何没有转到采购的话,需要将base信息再次进行设置??????
            if (item.getState() == OrderItemState.INIT){
                //将单位再次设置下去
                List<GoodsUnit> list_unit = goodsUnitService.queryListUnits(item.getGoodsId());
                item.setList_units(list_unit);
            }
        });
        return Result.success(order);
    }

    @PostMapping("/saveOrUpdateOrder")
    @Transactional
    public Result saveOrUpdateOrder(@RequestBody Order order){
        List<OrderItem> list_items_new = order.getList_items();
        //将删除掉的数据筛选出来---删除掉
        if (order.getId() != null && order.getId() > 0 ){ //重新编辑
            List<OrderItem> list_local_items = orderItemService.list(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()));
            List<Long> list_local_itemIds = list_local_items.stream().map(OrderItem::getId).toList();
            List<Long> list_new_itemIds = list_items_new.stream().map(OrderItem::getId).toList();
            //获取需要删除的
            List<Long> list_delete_ids = list_local_itemIds.stream().filter(itemId -> !list_new_itemIds.contains(itemId)).toList();
            orderItemService.removeBatchByIds(list_delete_ids);
        }

        User user = LansTools.getUser();
        order.setUid(user.getId());
        order.setDeptId(user.getMdId());
        order.setMdId(user.getMdId());
        order.setState(OrderState.INIT);
        order.setType(OrderType.SG);

        Dept dept = deptService.getById(user.getMdId());
        if (dept != null){
            order.setDeptName(dept.getDeptName());
        }

        order.setEnterpriseId(LansTools.getEnterPriseId());

        orderService.saveOrUpdate(order);
//        Supplier pszx = supplierService.getPszx(LansTools.getEnterPriseId());
//        Dept dept_pszx = deptService.getByType(DeptType.PSZX, order.getEnterpriseId()).get(0);
        order.getList_items().forEach(item ->{
            item.setPlainTime(order.getPlainTime());
            item.setOrderId(order.getId());
            item.setDeptId(dept.getId());


            if (item.getRatio().compareTo(BigDecimal.ONE) == 0){//不是双单位的
                item.setBaseOrderCount(new BigDecimal(item.getOrderCount()));
                item.setBasePrice(new BigDecimal(item.getGoodsPrice()));
//                item.setBaseUnitName(item.getBaseUnitName());//上个接口已经设置了
//                item.setMultiUnit(false);//上个接口已经设置了

            }else{
                //需要计算价格
                BigDecimal base_price = new BigDecimal(item.getGoodsPrice()).divide(item.getRatio(), 2, RoundingMode.HALF_UP);
                item.setBasePrice(base_price);
                BigDecimal base_order_count = new BigDecimal(item.getOrderCount()).multiply(item.getRatio());
                item.setBaseOrderCount(base_order_count);
//                item.setBaseUnitName(item.getBaseUnitName());//上个接口已经设置了
//                item.setMultiUnit(true); //上个接口已经设置了
            }
        });

        orderItemService.saveOrUpdateBatch(order.getList_items());


        return  Result.success();
    }



}




















