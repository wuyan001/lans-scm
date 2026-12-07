package com.lans.scm.controller.supplier;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.json.OptionBatchBean;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("goodsSupplier")
public class SupplierGoodsController {


    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;

    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    DeptService deptService;
    @Autowired
    SupplierGoodsMdService supplierGoodsMdService;


    @PostMapping("/bind")
    @Transactional(rollbackFor = Exception.class)
//    public Result bind(@RequestParam("supplierId") int supplierId, @RequestBody List<Integer> listgoodsIds) {
    public Result bind(@RequestParam("supplierId") int supplierId, @RequestBody List<Goods> list_goods) {
        //需要携带上价格---配送中心不需要了

        List<Long> list_new_goodsIds = list_goods.stream().map(Goods::getId).map(Integer::longValue).toList();
        //获取当前供应商的清单
        List<SupplierGoods> list_old_goods = supplierGoodsService.list(new LambdaQueryWrapper<SupplierGoods>().eq(SupplierGoods::getSupplierid, supplierId));
        List<Integer> list_old_goodsIds = list_old_goods.stream().map(SupplierGoods::getGoodsid).map(Long::intValue).toList();
        //1.将需要删除的选出来
        List<SupplierGoods> list_delete_suppliergoods = list_old_goods.stream().filter(item -> !list_new_goodsIds.contains(item.getGoodsid())).toList();
        supplierGoodsService.removeBatchByIds(list_delete_suppliergoods);
        List<Long> list_supplierGoodsId = list_delete_suppliergoods.stream().map(SupplierGoods::getId).toList();
        if (!list_supplierGoodsId.isEmpty()){
            supplierGoodsMdService.remove(new LambdaQueryWrapper<SupplierGoodsMd>().in(SupplierGoodsMd::getSupplierGoodsId, list_supplierGoodsId));
        }

        //2.将需要新增的选出来
        List<Goods> list_add_goods = list_goods.stream().filter(item -> !list_old_goodsIds.contains(item.getId())).toList();

        List<SupplierGoods> list = list_add_goods.stream().map(goods -> {
            SupplierGoods supplierGoods = new SupplierGoods();
            supplierGoods.setSupplierid(supplierId);
            supplierGoods.setGoodsid(goods.getId());
            supplierGoods.setGoodsPrice(goods.getPrice());
            return supplierGoods;
        }).toList();
        supplierGoodsService.saveOrUpdateBatch(list);

        return Result.success();
    }



    @GetMapping("/list")
    public Result list(int supplierId, @RequestParam(required = false) String goodsName) {
        int enterPriseId = LansTools.getEnterPriseId();
        QueryWrapper<SupplierGoods> queryWrapper = new QueryWrapper<SupplierGoods>()
                .eq("supplierid", supplierId)
                .orderByDesc("id");
        List<SupplierGoods> list = supplierGoodsService.list(queryWrapper);
        List<SupplierGoods> list_search = new ArrayList<>();
        if (StrUtil.isNotEmpty(goodsName)) { //搜索
            String regex = "^\\w+";
            List<Goods> list_search_goods;
            if (goodsName.matches(regex)){ //简拼
                list_search_goods =    goodsService.list(new QueryWrapper<Goods>().like("jp", goodsName).eq("enterpriseId", enterPriseId));
            }else{//名称
                list_search_goods =    goodsService.list(new QueryWrapper<Goods>().like("name", goodsName).eq("enterpriseId", enterPriseId));
            }

            if (list_search_goods.isEmpty()) {
                return Result.success(list_search);
            } else {
                for (Goods goods : list_search_goods) {
                    SupplierGoods supplierGoods = list.stream().filter(item -> item.getGoodsid() == goods.getId()).findFirst().orElse(null);
                    if (supplierGoods == null) { //是否已绑定
                        supplierGoods = new SupplierGoods();
                        supplierGoods.setGoodsid(goods.getId());
                        supplierGoods.setSupplierid(supplierId);
                        supplierGoods.setBind(false);

                    }

                    list_search.add(supplierGoods);
                };
                list = list_search;

            }
        }
        //获取配送中心供应商
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, enterPriseId).get(0);
        Supplier supplier_pszx = supplierService.getPszx(enterPriseId);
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
//            Unit unit_ys = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.WEIGHT.getType());
//            goods.setUnit_ys(unit_ys.getName());


            Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
            goods.setUnit_base(unit_base.getName());

            //需要判断价格是否都一样呢
            List<SupplierGoodsMd> list_suppliergoodsmd = supplierGoodsMdService.list(new LambdaQueryWrapper<SupplierGoodsMd>().eq(SupplierGoodsMd::getSupplierGoodsId, goodsSupplier.getId()));

            if (list_suppliergoodsmd.isEmpty()){
                goodsSupplier.setGoodsPrice(goodsSupplier.getGoodsPrice());
            }else{
                //判断他们的价格是否和外部的价格一致
                boolean noEveryMatch = list_suppliergoodsmd.stream().anyMatch(item -> !item.getGoodsPrice().equals(goodsSupplier.getGoodsPrice()));
                goodsSupplier.setGoodsPrice(noEveryMatch ?" - " : goodsSupplier.getGoodsPrice());

            }

            goodsSupplier.setSupplier(supplier);
            goodsSupplier.setGoods(goods);

            //给supplierGoods也设置属性---方便excel导出
            goodsSupplier.setGoodsName(goods.getName());
            goodsSupplier.setGoodsBaseUnit(unit_base.getName());
            goodsSupplier.setGoodsSpec(goods.getSpec());



           //获取仓库---配送中心才获取
            if (supplierId == supplier_pszx.getId()){//获取仓库
                //依据商品获取配送配送中心
                List<InventoryItems> list_inventoryItems = inventoryItemsService.getByGoodsId(goods.getId(), dept_pszx.getId());
               if (list_inventoryItems.isEmpty()){
                   goodsSupplier.setInventoryItems(new InventoryItems());
               }else{
                   InventoryItems inventoryItems = list_inventoryItems.get(0);
                   goodsSupplier.setInventoryItems(inventoryItems);
                   goodsSupplier.setInventoryName(inventoryItems.getInventoryName());
                   goodsSupplier.setInventoryId(inventoryItems.getInventoryId());
               }

            }


//            if (!StrUtil.isEmptyIfStr(goodsSupplier.getExcludeMdIds())){
//                goodsSupplier.setExcludeMdTitle("共"+goodsSupplier.getExcludeMdIds().split(",").length+"家");
//            }

        }
     list.sort(Comparator.comparing(SupplierGoods::getInventoryId));
        return Result.success(list);
    }

    /**
     * 配送中心,供应商---重新绑定商品
     */
    @PostMapping("/bindOrUnBind")
    @Transactional
    public Result bindOrUnBind(@RequestBody SupplierGoods supplierGoods) {

        if (supplierGoods.isBind()){ //已经是绑定的---那么就解绑
            boolean b = supplierGoodsService.removeById(supplierGoods.getId());
            //库存中也删除掉
//            inventoryItemsService.removeById(supplierGoods.getInventoryItems().getId());
        }else{//增加绑定---要是配送中心的话
            boolean b = supplierGoodsService.saveOrUpdate(supplierGoods);
        }
        //获取商品----对应的仓库详单
//        InventoryItems inventoryItems = supplierGoods.getInventoryItems();
//        if (inventoryItems != null){
//            if (inventoryItems.getId()==null){ //新绑定的
//                inventoryItemsService.save(inventoryItems);
//            }else{//解绑了的---需要删除---前端判断了--库存量是为0的了---前端上判断了
//                inventoryItemsService.removeById(inventoryItems.getId());
//            }
//        }
        return  Result.success();
    }

//    @PostMapping("/forceUnbind")
//    @Transactional
//    public Result forceUnbind(@RequestBody SupplierGoods supplierGoods){
//        //有库存要强制删除
//        //配送中心
//        supplierGoodsService.removeById(supplierGoods.getId());
//        //仓库---当前对应仓库中的删除---即使有库存
//        inventoryItemsService.removeById(supplierGoods.getInventoryItems().getId());
//
//        return Result.success();
//    }

    @PostMapping("/updateSupplierGoodsPirce")
    @Transactional
    public Result updateSupplierGoodsPirce(@RequestBody SupplierGoods supplierGoods) {
        if (!supplierGoods.isBind()){
            return  Result.error("请先绑定商品");
        }
        supplierGoodsService.updateById(supplierGoods);
        //统一修改价格---查看是否有门店的价格---有的话，统一修改，没有的话，就不用动
        List<SupplierGoodsMd> list = supplierGoodsMdService.list(new LambdaQueryWrapper<SupplierGoodsMd>().eq(SupplierGoodsMd::getSupplierGoodsId, supplierGoods.getId()));
        if (!list.isEmpty()){
            list.forEach(item -> {
                item.setGoodsPrice(supplierGoods.getGoodsPrice());
                supplierGoodsMdService.updateById(item);
            });
        }
        return Result.success();
    }

    @GetMapping("/listBySupplierId_rk")
  public Result listBySupplierId_rk(int supplierId){
        List<OrderItem> list_items = new ArrayList<>();
        //获取配送中心
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);
        List<SupplierGoods> list_supplier_goods = supplierGoodsService.list(new QueryWrapper<SupplierGoods>().eq("supplierid", supplierId));
        for (SupplierGoods supplierGoods : list_supplier_goods) {
            Goods goods = goodsService.getById(supplierGoods.getGoodsid());
            if (goods == null){
                continue;
            }
            //获取单位
            Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
            //构建虚拟订单
            OrderItem item = new OrderItem();
            item.setGoodsName(goods.getName());
            item.setUnit(unit_base.getName());
            item.setGoodsSpec(goods.getSpec());
            item.setGoodsId(goods.getId());

            //获取仓库详单
            InventoryItems inventoryItems = inventoryItemsService.getByGoodsId2(goods.getId(), dept_pszx.getId());
            if (inventoryItems == null){
                inventoryItems = new InventoryItems();
            }
            item.setInventoryItems(inventoryItems);
            list_items.add(item);
        }
        return  Result.success(list_items);
    }


//    @PostMapping("/changegoodsSource")
    @PostMapping("/changegoodsSource")
    public  Result changegoodsSource (@RequestBody SupplierGoods bean){
        //修改货源方式----并且还有修改是否是日询价
        supplierGoodsService.updateById(bean);
        return  Result.success();
    }
    @PostMapping("/changeDaliyXjFlag")
    public Result changeDaliyXjFlag(@RequestBody SupplierGoods bean){
        boolean update = supplierGoodsService.update(new LambdaUpdateWrapper<SupplierGoods>()
                .set(SupplierGoods::isDailyXj, bean.isDailyXj())
                .eq(SupplierGoods::getId, bean.getId()));
        return  Result.success();
    }
    @PostMapping("/bindExcludeMds")
    public Result bindExcludeMds(@RequestBody SupplierGoods supplierGoods){
         supplierGoodsService.updateById(supplierGoods);
         return  Result.success();
    }


    @GetMapping("/bindExcludeMd")
    @Transactional(rollbackFor = Exception.class)
    public Result bindExcludeMd(long supplierGoodsId, int mdId,boolean exclude){
        SupplierGoods supplierGoods = supplierGoodsService.getById(supplierGoodsId);
        ArrayList<Integer> list_exclude_mdIds = new ArrayList<>();
        if (!StrUtil.isEmptyIfStr(supplierGoods.getExcludeMdIds())){
//            list_exclude_mdIds = Arrays.stream(supplierGoods.getExcludeMdIds().split(",")).map(Integer::parseInt).toList();
            list_exclude_mdIds = Arrays.stream(supplierGoods.getExcludeMdIds().split(",")).map(Integer::parseInt).collect(Collectors.toCollection(ArrayList::new));
        }
        if (exclude){//排除了---应当增加上
            if (!list_exclude_mdIds.contains(mdId)){
                list_exclude_mdIds.add(mdId);
            }
        }else{//不排除了---应当去掉
            if (list_exclude_mdIds.contains(mdId)){
                list_exclude_mdIds.remove(Integer.valueOf(mdId));
                //在这里----supplier-md-price中也应当去掉
//                boolean remove = supplierGoodsMdService.remove(new LambdaUpdateWrapper<SupplierGoodsMd>()
//                        .eq(SupplierGoodsMd::getSupplierGoodsId, supplierGoodsId));


            }
        }
        if (list_exclude_mdIds.isEmpty()){
            supplierGoods.setExcludeMdIds(null);
        }else{
            supplierGoods.setExcludeMdIds(list_exclude_mdIds.stream().map(String::valueOf).collect(Collectors.joining(",")));
        }
        System.out.println(supplierGoods.getExcludeMdIds());
        supplierGoodsService.update(new LambdaUpdateWrapper<SupplierGoods>()
                .set(SupplierGoods::getExcludeMdIds, supplierGoods.getExcludeMdIds())
                .eq(SupplierGoods::getId, supplierGoodsId));
        return  Result.success();
    }


    @PostMapping("/changeBatchOption")
    public Result  changeBatchOption(@RequestBody OptionBatchBean options){
        System.out.println( options);
        boolean update = supplierGoodsService.update(new LambdaUpdateWrapper<SupplierGoods>()
                .set(SupplierGoods::isDailyXj, options.isDailyXj())
                .set(SupplierGoods::getGoodsSource, options.getGoodsSource())
                .in(SupplierGoods::getId, options.getList_suppliergoodsIds()));
        return  Result.success();
    }
}

























