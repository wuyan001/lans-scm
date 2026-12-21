package com.lans.scm.controller.inventory;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.common.RoleTags;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.apache.ibatis.annotations.Param;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("inventory")
public class InventoryController {

    @Autowired
    InventoryService inventoryService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    DeptService deptService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    GoodstypeService goodstypeService;
    @Autowired
    TaskSerialProductService taskSerialProductService;


    @RequestMapping("/list_md")
    public Result list_md() {
        //1.获取所有门店
        List<Dept> list_md = deptService.getByType(DeptType.MD, LansTools.getEnterPriseId());
        if (list_md.isEmpty()) {
            return Result.success();
        } else {
            List<Integer> list_mdIds = list_md.stream().map(Dept::getId).toList();
            List<Inventory> list = inventoryService.list(new QueryWrapper<Inventory>().in("deptId", list_mdIds));
            list.forEach(item -> {
                Dept dept = deptService.getById(item.getDeptId());
                item.setMdName(dept == null ? "" : dept.getDeptName());

            });
            return Result.success(list);
        }
    }


    @RequestMapping("/list_pszx")
    public Result list_pszx() {
        //1.获取配送中心
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);
        List<Inventory> list = inventoryService.list(new QueryWrapper<Inventory>().eq("deptId", dept_pszx.getId()));
        if (list.isEmpty()) {
            return Result.success();
        } else {
            list.forEach(inventory -> {
                //增加一个供货品类
                List<InventoryItems> list_items = inventoryItemsService.list(new LambdaQueryWrapper<InventoryItems>().eq(InventoryItems::getInventoryId, inventory.getId()));
                inventory.setCount_items(list_items.size());
                //库存成本金额
                BigDecimal sum = new BigDecimal("0");
                for (InventoryItems item : list_items) {
                    if (StrUtil.isEmptyIfStr(item.getCostPrice())) {
                        item.setCostPrice("0");
                    }
                    sum = sum.add(new BigDecimal(item.getCount()).multiply(new BigDecimal(item.getCostPrice())));
                }
                inventory.setSum_cost(sum.setScale(2, RoundingMode.HALF_UP).toPlainString());
            });
            return Result.success(list);
        }
    }

    @RequestMapping("/list_jgzx")
    public Result list_jgzx() {
        //1.获取配送中心
        Dept dept_pszx = deptService.getByType(DeptType.ProcessingCenter, LansTools.getEnterPriseId()).get(0);
        List<Inventory> list = inventoryService.list(new QueryWrapper<Inventory>().eq("deptId", dept_pszx.getId()));
        if (list.isEmpty()) {
            return Result.success();
        } else {
            list.forEach(inventory -> {
                //增加一个供货品类
                List<InventoryItems> list_items = inventoryItemsService.list(new LambdaQueryWrapper<InventoryItems>().eq(InventoryItems::getInventoryId, inventory.getId()));
                inventory.setCount_items(list_items.size());
                //库存成本金额
                BigDecimal sum = new BigDecimal("0");
                for (InventoryItems item : list_items) {
                    if (StrUtil.isEmptyIfStr(item.getCostPrice())) {
                        item.setCostPrice("0");
                    }
                    sum = sum.add(new BigDecimal(item.getCount()).multiply(new BigDecimal(item.getCostPrice())));
                }
                inventory.setSum_cost(sum.setScale(2, RoundingMode.HALF_UP).toPlainString());
            });
            return Result.success(list);
        }
    }

    @PostMapping("/saveOrUpdate_md")
    @Transactional
    public Result saveOrUpdate_md(@RequestBody Inventory inventory) {
        int enterPriseId = LansTools.getEnterPriseId();
        inventory.setEnterpriseId(enterPriseId);
        boolean b = inventoryService.saveOrUpdate(inventory);
//        addUser(inventory, enterPriseId);
        return Result.success();
    }

    @PostMapping("/saveOrUpdate_pszx")
    @Transactional
    public Result saveOrUpdate_pszx(@RequestBody Inventory inventory) {
        boolean addMode = inventory.getId() == null ||inventory.getId() == 0 ;

        //获取配送中心
        int enterPriseId = LansTools.getEnterPriseId();
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, enterPriseId).get(0);
        inventory.setEnterpriseId(enterPriseId);
        inventory.setDeptId(dept_pszx.getId());
        boolean b = inventoryService.saveOrUpdate(inventory);
//        addUser(inventory, enterPriseId);






        return Result.success();
    }

    @PostMapping("/saveOrUpdate_jgzx")
    @Transactional
    public Result saveOrUpdate_jgzx(@RequestBody Inventory inventory) {
        boolean addMode = inventory.getId() == null ||inventory.getId() == 0 ;

        //获取加工中心
        int enterPriseId = LansTools.getEnterPriseId();
        Dept dept_jgzx = deptService.getByType(DeptType.ProcessingCenter, enterPriseId).get(0);
        inventory.setEnterpriseId(enterPriseId);
        inventory.setDeptId(dept_jgzx.getId());
        boolean b = inventoryService.saveOrUpdate(inventory);
//        addUser(inventory, enterPriseId);
        //增加默认引擎

        return Result.success();
    }


    @PostMapping("/update")
    @Transactional
    public Result update(@RequestBody Inventory inventory) {
        boolean b = inventoryService.updateById(inventory);
        return Result.success();
    }


    @GetMapping("/listItems")
    public Result listItems(int inventoryId) {
        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());
        List<InventoryItems> list = inventoryItemsService.list(new LambdaQueryWrapper<InventoryItems>().eq(InventoryItems::getInventoryId, inventoryId));

        list.forEach(item -> {
            Goods goods = goodsService.getById(item.getGoodsId());
            if (goods == null) return;
//            Unit unit_order = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.ORDER.getType());
//            goods.setUnit_order(unit_order.getName());


            Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
            goods.setUnit_base(unit_base.getName());
            item.setGoods(goods);

        });
        return Result.success(list);
    }

    @GetMapping("/listItems_page")
    public Result listItems_page(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                                 @RequestParam(name = "pageSize", defaultValue = "50") Long pageSize,String inventoryIds,String goodsName) {
         if (inventoryIds != null){
             LambdaQueryWrapper<InventoryItems> wrapper = new LambdaQueryWrapper<InventoryItems>().inSql(InventoryItems::getInventoryId, inventoryIds);

             if (!StrUtil.isEmptyIfStr(goodsName)){
                 wrapper.exists( "select 1 from goods where goods.name like CONCAT('%', {0}, '%') and goods.id = inventory_items.goodsId",goodsName);
             }

             Page<InventoryItems> page = inventoryItemsService.page(new Page<>(currentPage, pageSize), wrapper);
             List<InventoryItems> list = page.getRecords();
             list.forEach(item -> {
                 Goods goods = goodsService.getById(item.getGoodsId());
                 if (goods == null) return;
//                 Unit unit_order = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.ORDER.getType());
//                 goods.setUnit_order(unit_order.getName());
                 Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
                 goods.setUnit_base(unit_base.getName());
                 item.setGoods(goods);

             });
             return Result.success(page);
         }else{
             return Result.success(new Page<InventoryItems>());
         }
    }



    /**
     * 依据货品及当前选择的仓库查询可用的序列号
     */
    @GetMapping("/listCanUseSerialCode")
    public Result listCanUseSerialCode(long goodsId, String inventoryIds) {
        if (StrUtil.isEmptyIfStr(inventoryIds)) {
            return Result.success(List.of());
        }
        List<TaskSerialProduct> list = taskSerialProductService.lambdaQuery()
                .eq(TaskSerialProduct::getEnterpriseId, LansTools.getEnterPriseId())
                .eq(TaskSerialProduct::getGoodsId, goodsId)
                .eq(TaskSerialProduct::isCanuse, true)
                .inSql(TaskSerialProduct::getInventoryId, inventoryIds)
                .orderByAsc(TaskSerialProduct::getSerialCode)
                .list();
        return Result.success(list);
    }

    @GetMapping("/listByDeptId")
    public Result listByDeptId(int deptId, int inventoryId) {
        if (deptId > 0) {
            List<Inventory> list = inventoryService.list(new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeptId, deptId));
            return Result.success(list);
        } else if (inventoryId > 0) {
            List<Inventory> list = inventoryService.list(new LambdaQueryWrapper<Inventory>().eq(Inventory::getId, inventoryId));
            return Result.success(list);
        }

        return Result.success(new ArrayList<Inventory>());

    }


    @GetMapping("/listPszxInventories")
    public Result listPszxInventories() {
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);
        List<Inventory> list = inventoryService.list(new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeptId, dept_pszx.getId()));
        return Result.success(list);
    }

    @GetMapping("/listJgzxInventories")
    public Result listJgzxInventories() {
        Dept dept_jgzx = deptService.getByType(DeptType.ProcessingCenter, LansTools.getEnterPriseId()).get(0);
        List<Inventory> list = inventoryService.list(new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeptId, dept_jgzx.getId()));
        return Result.success(list);
    }

    @PostMapping("/importInventoryData")
    @Transactional(rollbackFor = Exception.class)
    public Result importInventoryData(@Param("type") int type, @RequestBody List<InventoryItems> list) {
        int enterPriseId = LansTools.getEnterPriseId();
        int deptId = 0;
        if (type == 1) {//配送中心
            deptId = deptService.getByType(DeptType.PSZX, enterPriseId).get(0).getId();
        } else if (type == 2) {//加工中心
            deptId = deptService.getByType(DeptType.ProcessingCenter, enterPriseId).get(0).getId();
        }
        //以仓库名称进行分组
        Map<String, List<InventoryItems>> map_invnetory_items = list.stream().collect(Collectors.groupingBy(InventoryItems::getInventoryName));
        for (Map.Entry<String, List<InventoryItems>> entry : map_invnetory_items.entrySet()) {
            String inventoryName = entry.getKey();
            List<InventoryItems> list_items = entry.getValue();

            //1.本地仓库对应
            List<Inventory> list_inventory = inventoryService.lambdaQuery()
                    .eq(Inventory::getInventoryName, inventoryName)
                    .eq(Inventory::getDeptId, deptId)
                    .eq(Inventory::getEnterpriseId, enterPriseId)
                    .list();
            Inventory inventory;
            if (list_inventory.isEmpty()) {
                inventory = new Inventory();
                inventory.setInventoryName(inventoryName);
                inventory.setDeptId(deptId);
                inventory.setEnterpriseId(enterPriseId);
                inventoryService.save(inventory);
            } else {
                inventory = list_inventory.get(0);
            }

            //2.货品对应
            for (InventoryItems inventoryItems : list_items) {
                List<Goods> list_goods = goodsService.lambdaQuery().eq(Goods::getName, inventoryItems.getGoodsName()).eq(Goods::getEnterpriseId, enterPriseId).list();
                Goods goods;
                if (list_goods.isEmpty()) {
                    throw new RuntimeException("没有找到:" + inventoryItems.getGoodsName() + ",请先建立此商品");
                } else {
                    goods = list_goods.get(0);
                }
                //3.查看本地仓库中是否有此货品
                List<InventoryItems> list_local_goods = inventoryItemsService.lambdaQuery()
                        .eq(InventoryItems::getGoodsId, goods.getId())
                        .eq(InventoryItems::getDeptId, deptId) //有仓库id--那么这里就不需要了
//                        .eq(InventoryItems::getInventoryId, inventory.getId())//仓库id--不能
                        .list();
                InventoryItems item;
                if (!list_local_goods.isEmpty()) {//本地仓库已有
                    item = list_local_goods.get(0);
                } else {//本地仓库没有
                    item = new InventoryItems();
                }
                //4.仓库详单更新
                item.setGoodsId(Long.valueOf(goods.getId()));
                item.setInventoryId(inventory.getId());
                item.setDeptId(deptId);
                item.setCount(inventoryItems.getCount());
                item.setEnterpriseId(enterPriseId);
                item.setCostPrice(inventoryItems.getCostPrice());
                inventoryItemsService.saveOrUpdate(item);
            }
        }


        return Result.success();
    }

    @GetMapping("/exportGoodsData")
    public Result exportGoodsData(int type) {
        int enterPriseId = LansTools.getEnterPriseId();
        int deptId = 0;
        if (type == 1) {//配送中心
            deptId = deptService.getByType(DeptType.PSZX, enterPriseId).get(0).getId();
        } else if (type == 2) {//加工中心
            deptId = deptService.getByType(DeptType.ProcessingCenter, enterPriseId).get(0).getId();
        }
        //1.获取明细
        List<InventoryItems> list_items = inventoryItemsService.lambdaQuery()
                .eq(InventoryItems::getDeptId, deptId)
                .eq(InventoryItems::getEnterpriseId, enterPriseId)
                .list();
        //2.以仓库做区分
        List<InventoryItems> list_result = new ArrayList<>();
        Map<Integer, List<InventoryItems>> map_inventoryId_list = list_items.stream().collect(Collectors.groupingBy(InventoryItems::getInventoryId));
        for (Map.Entry<Integer, List<InventoryItems>> entry : map_inventoryId_list.entrySet()) {
            Integer inentoryId = entry.getKey();
            List<InventoryItems> list_items2 = entry.getValue();
            Inventory inventory = inventoryService.getById(inentoryId);
            for (InventoryItems inventoryItems : list_items2) {
                Goods goods = goodsService.getById(inventoryItems.getGoodsId());
                inventoryItems.setGoodsName(goods.getName());
                inventoryItems.setGoodsSpec(goods.getSpec());
                inventoryItems.setInventoryName(inventory.getInventoryName());
                //单位查询
//                Unit unit = goodsUnitService.findUnitByType(inventoryItems.getGoodsId(), GoodsUnitType.ORDER.getType());
                Unit unit = goodsUnitService.findUnitByType(inventoryItems.getGoodsId(), GoodsUnitType.BASE.getType());
                if (unit != null) {
                    inventoryItems.setGoodsUnit(unit.getName());
                }
            }
            list_result.addAll(list_items2);
        }
        return Result.success(list_result);
    }
}



























