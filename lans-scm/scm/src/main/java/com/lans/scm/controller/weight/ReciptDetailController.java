package com.lans.scm.controller.weight;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/receiptDetail")
public class ReciptDetailController {

    @Autowired
    OrderItemService orderItemService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    OrderService orderService;
    @Autowired
    DeptService deptService;
    @Autowired
    InventoryItemsService inventoryItemsService;


    @PostMapping("/updateOrderItem")
    public Result updatePriceAndOrderNum(@RequestBody OrderItem orderItem){
        //要是价格变动的话---需要同步
        //价格---直接修改供货清单就可以
        SupplierGoods supplierGoods = supplierGoodsService.getOneOpt(new QueryWrapper<SupplierGoods>().eq("supplierid", orderItem.getSupplierId()).eq("goodsid", orderItem.getGoodsId())).orElse(null);
        if (supplierGoods != null && supplierGoods.getGoodsPrice() != null){
            if (!supplierGoods.getGoodsPrice().equals(orderItem.getGoodsPrice())){
                supplierGoods.setGoodsPrice(orderItem.getGoodsPrice());
                supplierGoodsService.updateById(supplierGoods);
            }
        }
        //修改价格和订单量
        boolean update = orderItemService.update(new UpdateWrapper<OrderItem>()
                .set("goodsPrice", orderItem.getGoodsPrice())
                .set("psCount", orderItem.getPsCount()).eq("id", orderItem.getId()));
        return Result.success(update);
    }

    @GetMapping("listBygoodsNameDim_pszx")
    public Result listBygoodsNameDim_pszx(String goodsName) {
        List<OrderItem> list_items = new ArrayList<>();
        List<Goods> list = goodsService.list(new QueryWrapper<Goods>().like("name", goodsName).eq("enterpriseId", LansTools.getEnterPriseId()));
        //获取配送中心
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);

        list.forEach(goods -> {
            //获取单位
            Unit unit_order = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
            //构建虚拟订单
            OrderItem item = new OrderItem();
            item.setGoodsName(goods.getName());
            item.setUnit(unit_order.getName());
            item.setGoodsSpec(goods.getSpec());
            item.setGoodsId(goods.getId());

            //获取仓库详单
            InventoryItems inventoryItems = inventoryItemsService.getByGoodsId2(goods.getId(), dept_pszx.getId());
             if (inventoryItems == null){
                     inventoryItems = new InventoryItems();
             }
            item.setInventoryItems(inventoryItems);
            list_items.add(item);
        });
        return  Result.success(list_items);
    }


      @GetMapping("removeById")
      @Transactional
      public Result removeById(int orderItemId){
          OrderItem orderItem = orderItemService.getById(orderItemId);
          //1.更新订单中的数量
          Order order = orderService.getById(orderItem.getOrderId());
          int remain_count = Integer.parseInt(order.getCount()) - 1;
          order.setCount(remain_count+"");
          orderService.updateById(order);
          //2.删除详单
          orderItemService.removeById(orderItemId);
          return Result.success();
      }

//      @PostMapping("addItem")
//      @Transactional
//      public Result addItem(@RequestParam("orderId")Long orderId,@RequestBody OrderItem orderItem){
//           orderItem.setOrderId(orderId);
//
//           //需要查找验收单位
//          //设置称重单位
//          GoodsUnit unit_weight = goodsUnitService.findGoodsUnitByType(orderItem.getGoodsId(), GoodsUnitType.WEIGHT.getType());
//          orderItem.setUnitWeight(unit_weight.getCurrUnitName());
//
//
//
//
//           orderItemService.save(orderItem);
//           //修改订单中的数量
//           Order order = orderService.getById(orderId);
//           order.setCount(Integer.parseInt(order.getCount())+1+"");
//           orderService.updateById(order);
//           return Result.success(orderItem);
//      }
}


















