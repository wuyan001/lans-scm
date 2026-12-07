package com.lans.scm.controller.pszx;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.service.*;
import com.lans.scm.util.CommonUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.AutoConfigureOrder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

@RestController
@RequestMapping("/pszx/supplyList")
public class SupplyListController {

    @Autowired
    SupplierService supplierService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    SupplierGoodsMdService supplierGoodsMdService;
    @Autowired
    DeptService deptService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    InventoryService inventoryService;

//    @GetMapping("/list")
//    public Result list(String goodsName) {
//        //1.获取配送中心
//        int enterPriseId = LansTools.getEnterPriseId();
//        Supplier supplier_pszx = supplierService.getPszx(enterPriseId);
//
////        IPage<SupplierGoods> page = supplierGoodsService.selectSupplierGoodsPage(new Page<>(currentPage, pageSize), supplier_pszx.getId(), goodsName);
//
//
//
//        LambdaQueryWrapper<SupplierGoods> queryWrapper = new LambdaQueryWrapper<SupplierGoods>().orderByDesc(SupplierGoods::getId);
//        queryWrapper.eq(SupplierGoods::getSupplierid, supplier_pszx.getId());
//        List<SupplierGoods> list = supplierGoodsService.list(queryWrapper);
//
////        Page<SupplierGoods> page = supplierGoodsService.page(new Page<>(currentPage, pageSize), queryWrapper);
////        List<SupplierGoods> list = page.getRecords();
//
//
//        List<SupplierGoods> list_search = new ArrayList<>();
//        if (StrUtil.isNotEmpty(goodsName)) { //搜索
//            String regex = "^\\w+";
//            List<Goods> list_search_goods;
//            if (goodsName.matches(regex)) { //简拼
//                list_search_goods = goodsService.list(new QueryWrapper<Goods>().like("jp", goodsName).eq("enterpriseId", enterPriseId));
//            } else {//名称
//                list_search_goods = goodsService.list(new QueryWrapper<Goods>().like("name", goodsName).eq("enterpriseId", enterPriseId));
//            }
//
//            if (list_search_goods.isEmpty()) {
//                return Result.success(list_search);
//            } else {
//                for (Goods goods : list_search_goods) {
//                    SupplierGoods supplierGoods = list.stream().filter(item -> item.getGoodsid() == goods.getId()).findFirst().orElse(null);
//                    if (supplierGoods == null) { //是否已绑定
//                        supplierGoods = new SupplierGoods();
//                        supplierGoods.setGoodsid(goods.getId());
//                        supplierGoods.setSupplierid(supplier_pszx.getId());
//                        supplierGoods.setBind(false);
//                    }
//                    list_search.add(supplierGoods);
//                }
//                list = list_search;
//
//            }
//        }
//
//        Iterator<SupplierGoods> iterator = list.iterator();
//        while (iterator.hasNext()) {
//            SupplierGoods goodsSupplier = iterator.next();
//            Supplier supplier = supplierService.getById(goodsSupplier.getSupplierid());
//            Goods goods = goodsService.getById(goodsSupplier.getGoodsid());
//            //过滤掉已删除商品
//            if (goods == null) {
//                iterator.remove();
//                continue;
//            }
//            //获取单位
//            Unit unit_ys = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.WEIGHT.getType());
//            goods.setUnit_ys(unit_ys.getName());
//
//            //需要判断价格是否都一样呢
//            List<SupplierGoodsMd> list_suppliergoodsmd = supplierGoodsMdService.list(new LambdaQueryWrapper<SupplierGoodsMd>()
//                    .eq(SupplierGoodsMd::getSupplierGoodsId, goodsSupplier.getId()));
//
//            if (list_suppliergoodsmd.isEmpty()) {
//                goodsSupplier.setGoodsPrice(goodsSupplier.getGoodsPrice());
//            } else {
//                //判断他们的价格是否和外部的价格一致
////                boolean noEveryMatch = list_suppliergoodsmd.stream().anyMatch(item -> !item.getGoodsPrice().equals(goodsSupplier.getGoodsPrice()));
//                boolean everyMatch = list_suppliergoodsmd.stream().allMatch(item -> item.getGoodsPrice().equals(goodsSupplier.getGoodsPrice()));
//                goodsSupplier.setStandardPrice(everyMatch);
////                goodsSupplier.setGoodsPrice(noEveryMatch ? " - " : goodsSupplier.getGoodsPrice());
//                goodsSupplier.setGoodsPrice( goodsSupplier.getGoodsPrice());
//
//            }
//            goodsSupplier.setSupplier(supplier);
//            goodsSupplier.setGoods(goods);
//            //给supplierGoods也设置属性---方便excel导出
//            goodsSupplier.setGoodsName(goods.getName());
//            goodsSupplier.setGoodsBaseUnit(unit_ys.getName());
//            goodsSupplier.setGoodsSpec(goods.getSpec());
//
//
//            Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);
//
//
//            //依据商品获取配送配送中心
//            List<InventoryItems> list_inventoryItems = inventoryItemsService.getByGoodsId(goods.getId(), dept_pszx.getId());
//            if (list_inventoryItems.isEmpty()) {
//                goodsSupplier.setInventoryItems(new InventoryItems());
//            } else {
//                InventoryItems inventoryItems = list_inventoryItems.get(0);
//                goodsSupplier.setInventoryItems(inventoryItems);
//                goodsSupplier.setInventoryName(inventoryItems.getInventoryName());
//                goodsSupplier.setInventoryId(inventoryItems.getInventoryId());
//            }
//        }
//        list.sort(Comparator.comparing(SupplierGoods::getInventoryId));
//        return Result.success(list);
//    }



    @GetMapping("/list2")
    public Result list2(String goodsName,int currentPage,int pageSize) {
        //1.获取配送中心
        int enterPriseId = LansTools.getEnterPriseId();
        Supplier supplier_pszx = supplierService.getPszx(enterPriseId);




        LambdaQueryWrapper<SupplierGoods> queryWrapper = new LambdaQueryWrapper<SupplierGoods>().orderByDesc(SupplierGoods::getId);
        queryWrapper.eq(SupplierGoods::getSupplierid, supplier_pszx.getId());
//        List<SupplierGoods> list = supplierGoodsService.list(queryWrapper);


        if (StrUtil.isNotEmpty(goodsName)){
            queryWrapper.exists("select 1 from goods where goods.id = supplier_goods.goodsid and name like '%"+goodsName+"%'");
        }

        Page<SupplierGoods> page = supplierGoodsService.page(new Page<>(currentPage, pageSize), queryWrapper);
        List<SupplierGoods> list = page.getRecords();




        Iterator<SupplierGoods> iterator = list.iterator();
        while (iterator.hasNext()) {
            SupplierGoods goodsSupplier = iterator.next();
            Supplier supplier = supplierService.getById(goodsSupplier.getSupplierid());
            Goods goods = goodsService.getById(goodsSupplier.getGoodsid());
            //过滤掉已删除商品
            if (goods == null) {
                iterator.remove();
                continue;
            }
            //获取单位
//            Unit unit_ys = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.WEIGHT.getType());
//            goods.setUnit_ys(unit_ys.getName());

            Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
            goods.setUnit_base(unit_base.getName());

            //需要判断价格是否都一样呢
            List<SupplierGoodsMd> list_suppliergoodsmd = supplierGoodsMdService.list(new LambdaQueryWrapper<SupplierGoodsMd>()
                    .eq(SupplierGoodsMd::getSupplierGoodsId, goodsSupplier.getId()));

            if (list_suppliergoodsmd.isEmpty()) {
                goodsSupplier.setGoodsPrice(goodsSupplier.getGoodsPrice());
            } else {
                //判断他们的价格是否和外部的价格一致
                boolean everyMatch = list_suppliergoodsmd.stream().allMatch(item -> item.getGoodsPrice().equals(goodsSupplier.getGoodsPrice()));
                goodsSupplier.setStandardPrice(everyMatch);
                goodsSupplier.setGoodsPrice( goodsSupplier.getGoodsPrice());

            }
            goodsSupplier.setSupplier(supplier);
            goodsSupplier.setGoods(goods);
            //给supplierGoods也设置属性---方便excel导出
            goodsSupplier.setGoodsName(goods.getName());
//            goodsSupplier.setGoodsBaseUnit(unit_ys.getName());
            goodsSupplier.setGoodsBaseUnit(unit_base.getName());
            goodsSupplier.setGoodsSpec(goods.getSpec());


//            Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);
//
//
//            //依据商品获取配送配送中心
//            List<InventoryItems> list_inventoryItems = inventoryItemsService.getByGoodsId(goods.getId(), dept_pszx.getId());
//            if (list_inventoryItems.isEmpty()) {
//                goodsSupplier.setInventoryItems(new InventoryItems());
//            } else {
//                InventoryItems inventoryItems = list_inventoryItems.get(0);
//                goodsSupplier.setInventoryItems(inventoryItems);
//                goodsSupplier.setInventoryName(inventoryItems.getInventoryName());
//                goodsSupplier.setInventoryId(inventoryItems.getInventoryId());
//            }
        }
//        list.sort(Comparator.comparing(SupplierGoods::getInventoryId));
        return Result.success(page);
    }



    @GetMapping("/getPszx")
    public Result getPszx() {
        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());
        return Result.success(supplier_pszx);
    }



}
























