package com.lans.scm.controller.mobile.plugs;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.common.PurchaseType;
import com.lans.scm.service.*;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/plug/temp")
public class TempOrderController {
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    GoodstypeService goodstypeService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    UserService userService;
    @Autowired
    private OrdersPurchaseService ordersPurchaseService;
    @Autowired
    private OrderItemPurchaseService orderItemPurchaseService;

    @GetMapping("listGoods")
   public Result listGoods(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                           @RequestParam(name = "pageSize", defaultValue = "30") Long pageSize,
                           String goodsName, Integer goodsTypeId,int uid){
        User user = userService.getById(uid);
        LambdaQueryWrapper<Goods> queryWrapper = new LambdaQueryWrapper<Goods>().eq(Goods::getEnterpriseId, user.getEnterpriseId());
        if (StrUtil.isNotEmpty(goodsName)) { //名称或者简拼
            String regex = "^\\w+";
            if (goodsName.matches(regex)) { //简拼
                queryWrapper.like(Goods::getJp, goodsName);
            } else {//名称
                queryWrapper.like(Goods::getName, goodsName);
            }
        }
        //类别
        if (ObjectUtil.isNotEmpty(goodsTypeId)) {
            List<Integer> list_goodsTypeIds = new ArrayList<>();
            queryGodosTypeId(goodsTypeId, list_goodsTypeIds);
            queryWrapper.in(Goods::getGoodsTypeId,list_goodsTypeIds);
        }

        Page<Goods> page = goodsService.page(new Page<Goods>(currentPage, pageSize), queryWrapper);
        List<Goods> list_goods = page.getRecords();
        list_goods.forEach(item -> {
            //1.查询单位
//            List<GoodsUnit> list_units = goodsUnitService.queryListUnits(item.getId());
//            if (!list_units.isEmpty()){
//                item.setUnit_order(list_units.get(0).getBaseUnitName());
//                item.setUnit_weight(list_units.get(0).getCurrUnitName());
//            }

            Unit unit_base = goodsUnitService.findUnitByType(item.getId(), GoodsUnitType.BASE.getType());
            item.setUnit_base(unit_base.getName());

            //2.查询类别
            Goodstype goodstype = goodstypeService.getOne(new QueryWrapper<Goodstype>().eq("id", item.getGoodsTypeId()));
            item.setGoodsType(goodstype != null ? goodstype.getName() : "未知类别");
        });
        return Result.success(page);
   }

   @GetMapping("listSuppliers")
   public Result listSuppliers(Long uid,String supplierName,String supplierCode){
       User user = userService.getById(uid);
       LambdaQueryChainWrapper<Supplier> wrapper = supplierService.lambdaQuery().eq(Supplier::getEnterpriseId, user.getEnterpriseId());
       if (!StrUtil.isEmptyIfStr(supplierName)){
           if (supplierName.matches("^\\d+")){
               wrapper.like(Supplier::getMobile, supplierName);
           }else{
               wrapper.like(Supplier::getSupplierName, supplierName);
           }
       }

       if (!StrUtil.isEmptyIfStr(supplierCode)){
           wrapper.eq(Supplier::getCode, supplierCode);
       }

       return Result.success(wrapper.list());

   }

    @PostMapping("pushTempOrder")
    @Transactional(rollbackFor = Exception.class)
    public Result pushTempOrder(Long uid,@RequestBody OrdersPurchase ordersPurchase){
        User user = userService.getById(uid);
        List<OrderItemPurchase> list_items = ordersPurchase.getList_items();

        ordersPurchase.setId(0L);
        ordersPurchase.setType(PurchaseType.order);
        ordersPurchase.setEnterpriseId(user.getEnterpriseId());
        ordersPurchase.setFromType("电子秤");
        //保存单据
        ordersPurchaseService.save(ordersPurchase);

        //2.详单处理
        list_items.forEach(item -> {
            item.setId(0L);
            item.setOrderId(ordersPurchase.getId());
            item.setEnterpriseId(user.getEnterpriseId());
            item.setType(PurchaseType.order);
        });

        orderItemPurchaseService.saveBatch(list_items);

        return Result.success();

    }

    //查询子类
    private void queryGodosTypeId(Integer goodsTypeId, List<Integer> list_goodsTypeIds) {
        list_goodsTypeIds.add(goodsTypeId);
        if (goodsTypeId != 0) {
            List<Integer> list_parentIds = goodstypeService.getIdsByParentId(goodsTypeId);
            list_parentIds.forEach(item -> {
                queryGodosTypeId(item, list_goodsTypeIds);
            });
        }
    }
}


























