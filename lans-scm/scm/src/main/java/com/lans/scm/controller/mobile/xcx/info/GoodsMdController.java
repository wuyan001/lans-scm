package com.lans.scm.controller.mobile.xcx.info;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.service.*;
import com.lans.scm.util.PinyinHelperUtils;
import com.lans.scm.util.Result;
import com.lans.scm.util.UUIDUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

@RequestMapping("xcx/info/goods")
@RestController
public class GoodsMdController {
    @Autowired
    GoodsService goodsService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    UserService userService;
    @Autowired
    DeptService deptService;
    @Autowired
    UnitService unitService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    GoodsUnitService goodsUnitService;

//    @PostMapping("/addGoods")
//    public Result addGoods(@RequestBody Goods goods){
//
//    }


    @GetMapping("/queryGoods")
    public Result queryGoods(String goodsName,int enterpriseId) {
        List<Goods> list = goodsService.list(new LambdaQueryWrapper<Goods>().eq(Goods::getName, goodsName).eq(Goods::getEnterpriseId,enterpriseId));
        return  Result.success(list);
    }


    @GetMapping("/querySuppliersDim")
    public Result querySuppliersDim(String supplierName,int enterpriseId) {
        List<Supplier> list = supplierService.list(new LambdaQueryWrapper<Supplier>().like(Supplier::getSupplierName, supplierName).eq(Supplier::getEnterpriseId,enterpriseId));
        return  Result.success(list);
    }

    @PostMapping("/addGoods")
    public Result addGoods(@RequestBody Goods goods,int uid){
        User user = userService.getById(uid);


        //1.先判断名称是否已有
        List<Goods> list_goods = goodsService.list(new LambdaQueryWrapper<Goods>().eq(Goods::getName, goods.getName()).eq(Goods::getEnterpriseId,user.getEnterpriseId()));
       if (!list_goods.isEmpty()){
           return  Result.error("当前货品已存在，无需添加");
       }
        //2.判断供应商是否是已有的供应商
       Supplier supplier = null;
        if (!StrUtil.isEmptyIfStr(goods.getSupplierName())){
            List<Supplier> list_supplier = supplierService.list(new LambdaQueryWrapper<Supplier>().eq(Supplier::getSupplierName, goods.getSupplierName()).eq(Supplier::getEnterpriseId,user.getEnterpriseId()));
            if (list_supplier.isEmpty()){
                return  Result.error("查询不到此供应商,请重新选择");
            }else{
                supplier = list_supplier.get(0);
            }
        }
        //3.查询是否有此单位
        Unit unit = null;
        List<Unit> list_unit = unitService.list(new LambdaQueryWrapper<Unit>().eq(Unit::getName, goods.getUnit_base()));
        if (list_unit.isEmpty()){
            return Result.error("请先添加此单位");
        }else{
            unit = list_unit.get(0);
        }
        //4.货品
        goods.setCreateTime( new Date());
        //编码
        String code = UUIDUtils.generateUuid(6);
        goods.setCode(code);
        //简拼
        goods.setJp(PinyinHelperUtils.getPinYinHeadChar(goods.getName()));
        goodsService.save(goods);

        //加供货清单
        if (supplier != null){
            SupplierGoods supplierGoods = new SupplierGoods();
            supplierGoods.setGoodsid(goods.getId());
            supplierGoods.setSupplierid(supplier.getId());
            supplierGoods.setGoodsPrice(goods.getPrice());
            supplierGoodsService.save(supplierGoods);
        }

        //加单位
        GoodsUnit goodsUnit = new GoodsUnit();
        goodsUnit.setType(GoodsUnitType.BASE.getType());
        goodsUnit.setRatio(BigDecimal.ONE);
        goodsUnit.setUnitId(unit.getId());
        goodsUnit.setUnitBaseId(unit.getId());
        goodsUnit.setGoodId(goods.getId());
        goodsUnitService.save(goodsUnit);

//        goodsUnit.setType(GoodsUnitType.SECOND.getType());
//        goodsUnitService.save(goodsUnit);


//        goodsUnit.setType(GoodsUnitType.WEIGHT.getType());
//        goodsUnitService.save(goodsUnit);


    	return Result.success();
    }
}
