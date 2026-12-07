package com.lans.scm.controller.inventory;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("inventoryItem")
public class InventoryItemController {
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    DeptService deptService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    InventoryService inventoryService;


    //配送中心和加工中心都会用到
    @PostMapping("/bind_pszx")
    @Transactional
    public Result bind_pszx(@RequestBody InventoryItems item) {

        int enterPriseId = LansTools.getEnterPriseId();
        Inventory inventory_curr = inventoryService.getById(item.getInventoryId());

        //1.获取本地仓库中货品信息
        List<Integer> list_dept_ids = deptService.getDeptIdsByTypes(enterPriseId, DeptType.PSZX, DeptType.ProcessingCenter);
        //2.查找本地local的库存---仓库变动
        List<InventoryItems> list_inventory_items_local = inventoryItemsService.getByGoodsAndDeptIds(Math.toIntExact(item.getGoodsId()), list_dept_ids);
        if (!list_inventory_items_local.isEmpty()) {
            InventoryItems inventory_local = list_inventory_items_local.get(0);
            boolean update = inventoryItemsService.lambdaUpdate()
                    .set(InventoryItems::getDeptId, inventory_curr.getDeptId())
                    .set(InventoryItems::getInventoryId, inventory_curr.getId())
                    .eq(InventoryItems::getId, inventory_local.getId()).update();
        }else{
            item.setEnterpriseId(enterPriseId);
            item.setDeptId(inventory_curr.getDeptId());
            item.setInventoryId(item.getInventoryId());
            inventoryItemsService.save(item);
        }
//        //查看下仓库中是否有这个东西---并且这个东西只能有一个
//        List<InventoryItems> list_inventoryitems = inventoryItemsService.list(new QueryWrapper<InventoryItems>().eq("deptId", inventory.getDeptId()).eq("goodsId", item.getGoodsId()));
//        if (list_inventoryitems.isEmpty()) {
//            item.setDeptId(inventory.getDeptId());
//            item.setEnterpriseId(enterPriseId);
//            inventoryItemsService.save(item);
//        } else if (list_inventoryitems.size() == 1){ //移库
//            InventoryItems inventoryItems = list_inventoryitems.get(0);
//            inventoryItems.setInventoryId(item.getInventoryId());
//            inventoryItemsService.updateById(inventoryItems);
//
//        }else{
//            return Result.error("当前仓库或其他仓库中已存在此商品,请刷新");
//        }

        return Result.success(item.getId());
    }

    //配送中心和加工中心都会用到
    @GetMapping("/bind_pszx_batch")
    @Transactional
    public Result bind_pszx_batch(int inventoryId, int goodsTypeId) {
        Inventory inventory_curr = inventoryService.getById(inventoryId);
        int enterPriseId = LansTools.getEnterPriseId();
        //1.获取本地仓库中货品信息
        List<Integer> list_dept_ids = deptService.getDeptIdsByTypes(enterPriseId, DeptType.PSZX, DeptType.ProcessingCenter);

        //3.将当前类别下的所有商品都选出来
        List<Goods> list_goods_type = goodsService.list(new QueryWrapper<Goods>().eq("goodsTypeId", goodsTypeId));
        for (Goods goods : list_goods_type) {

            //2.查找本地local的库存---仓库变动
            List<InventoryItems> list_inventory_items_local = inventoryItemsService.getByGoodsAndDeptIds(Math.toIntExact(goods.getId()), list_dept_ids);
            if (!list_inventory_items_local.isEmpty()) {
                InventoryItems inventory_local = list_inventory_items_local.get(0);
                boolean update = inventoryItemsService.lambdaUpdate()
                        .set(InventoryItems::getDeptId, inventory_curr.getDeptId())
                        .set(InventoryItems::getInventoryId, inventory_curr.getId())
                        .eq(InventoryItems::getId, inventory_local.getId()).update();
            }else{
                InventoryItems item = new InventoryItems();
                item.setEnterpriseId(enterPriseId);
                item.setGoodsId(Long.valueOf(goods.getId()));
                item.setDeptId(inventory_curr.getDeptId());
//                item.setInventoryId(item.getInventoryId());
                item.setInventoryId(inventoryId);
                inventoryItemsService.save(item);
            }
        }
        return Result.success();

    }

    @GetMapping("/unbind_pszx")
    @Transactional
    public Result unbind_pszx(int inventoryItemId) {
//        int enterPriseId = LansTools.getEnterPriseId();
        //1.获取配送中心供应商
//        Supplier supplier_pszx = supplierService.getPszx(enterPriseId);
        //2.判断仓库中此商品的数量
        InventoryItems item_local = inventoryItemsService.getById(inventoryItemId);
        if (item_local.getCount() == null || item_local.getCount().equals("0")) {
            inventoryItemsService.removeById(inventoryItemId);
            //供货清单中也移除
//            supplierGoodsService.remove(new QueryWrapper<SupplierGoods>().eq("goodsid", item_local.getGoodsId()).eq("supplierid", supplier_pszx.getId()));
            return Result.success();
        } else {
            return Result.error("此商品还有库存,不允许删除");
        }

    }
    @PostMapping("/unbind_batch_pszx")
    @Transactional(rollbackFor = Exception.class)
    public Result unbind_batch_pszx(@RequestBody List<InventoryItems> list) {
        int enterPriseId = LansTools.getEnterPriseId();
        list.forEach(item->{
            InventoryItems item_local = inventoryItemsService.getById(item.getId());
            if (item_local.getCount() == null || item_local.getCount().equals("0")) {
                inventoryItemsService.removeById(item);
                //供货清单中也移除
//                supplierGoodsService.remove(new QueryWrapper<SupplierGoods>().eq("goodsid", item_local.getGoodsId()).eq("supplierid", supplier_pszx.getId()));
            }
        });

        return Result.success();
    }

    @PostMapping("/updateYuzhi")
    public Result updateYuzhi(@RequestBody  InventoryItems item){
        inventoryItemsService.updateById(item);
        return  Result.success();
    }
    @PostMapping("/updateSalePrice_pszx")
    public Result updateSalePrice_pszx(@RequestBody  InventoryItems item){
        //获取配送中心
        Supplier supplier_pszx = supplierService.getPszx(item.getEnterpriseId());
//        List<SupplierGoods> list = supplierGoodsService.list(new LambdaQueryWrapper<SupplierGoods>()
//                .eq(SupplierGoods::getGoodsid, item.getGoodsId())
//                .eq(SupplierGoods::getSupplierid, supplier_pszx.getId()));
//        list.forEach(item2 ->{
//            item2.setGoodsPrice(item.getSalePrice());
//        });
        supplierGoodsService.update(new LambdaUpdateWrapper<SupplierGoods>()
                .eq(SupplierGoods::getGoodsid, item.getGoodsId())
                .eq(SupplierGoods::getSupplierid, supplier_pszx.getId())
                .set(SupplierGoods::getGoodsPrice, item.getSalePrice()));

        return  Result.success();
    }


//    @GetMapping("listMdInventoryItemsBygoodsNameDim")
//    public Result listMdInventoryItemsBygoodsNameDim(String goodsName) {
//        User user = LansTools.getUser();
//        List<InventoryItems> list_items =   inventoryItemsService.listInventoryItemsBygoodsNameDim(goodsName, user.getMdId(),user.getEnterpriseId());
//        return Result.success(list_items);
//    }
}

















