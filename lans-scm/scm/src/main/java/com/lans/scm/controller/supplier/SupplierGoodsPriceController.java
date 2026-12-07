package com.lans.scm.controller.supplier;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.json.SupplierGoodsMdPojo;
import com.lans.scm.service.*;
import com.lans.scm.util.CommonUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/supplierGoodsMd")
public class SupplierGoodsPriceController {
    @Autowired
    SupplierGoodsService supplierGoodsService;

    @Autowired
    SupplierGoodsMdService supplierGoodsMdService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    DeptService deptService;
    @Autowired
    SupplierShopsService supplierShopsService;
    @Autowired
    GoodsUnitService goodsUnitService;


    @GetMapping("/listGoodsPrice")
    public Result listGoodsPrice(int supplierGoodsId) {
        //提供的是goodsId与supplierId
        SupplierGoodsMdPojo pojo = new SupplierGoodsMdPojo();

        SupplierGoods supplierGoods = supplierGoodsService.getById(supplierGoodsId);

        Goods goods = goodsService.getById(supplierGoods.getGoodsid());
        //订货单位
//        GoodsUnit goodsUnit = goodsUnitService.findGoodsUnitByType(goods.getId(), GoodsUnitType.ORDER.getType());
//        goods.setUnit_order(goodsUnit.getCurrUnitName());
        GoodsUnit goodsUnit = goodsUnitService.findGoodsUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
        goods.setUnit_base(goodsUnit.getCurrUnitName());


        Supplier supplier = supplierService.getById(supplierGoods.getSupplierid());

        pojo.setGoods(goods);
        pojo.setSupplier(supplier);
        pojo.setSupplierGoods(supplierGoods);

        List<Integer> list_exclude_mdIds = Collections.emptyList();
        if (!StrUtil.isEmptyIfStr(supplierGoods.getExcludeMdIds())){
             list_exclude_mdIds = Arrays.stream(supplierGoods.getExcludeMdIds().split(",")).map(Integer::parseInt).toList();

        }
        //获取所有门店
        List<Dept> list_mds = deptService.queryAllMDByEnterId(LansTools.getEnterPriseId());

        //获取所有已有价格
        List<SupplierGoodsMd> list_supplier_goods = supplierGoodsMdService.list(new LambdaQueryWrapper<SupplierGoodsMd>().eq(SupplierGoodsMd::getSupplierGoodsId, supplierGoodsId));

        //针对每个门店配置自己的价格、属性等
        for (Dept md : list_mds) {
            //设置是否被配送中心排除了
            md.setExclude(list_exclude_mdIds.contains(md.getId()));
            SupplierGoodsMd supplierGoodsMd = list_supplier_goods.stream().filter(item -> item.getMdId().equals(md.getId())).findFirst().orElse(null);
            if (supplierGoodsMd == null){
                supplierGoodsMd = new SupplierGoodsMd();
                supplierGoodsMd.setMdId(md.getId());
                supplierGoodsMd.setSupplierGoodsId(supplierGoodsId);
                supplierGoodsMd.setGoodsPrice(supplierGoods.getGoodsPrice());//使用统一的价格
            }
            md.setSupplierGoodsMd(supplierGoodsMd);
        };

        pojo.setList_mds(list_mds);
        return Result.success(pojo);
    }

    @PostMapping("/updateGoodsPrice")
    @Transactional
    public Result updateGoodsPrice(@RequestBody List<SupplierGoodsMd> list){
        supplierGoodsMdService.saveOrUpdateBatch(list);

        List<Double> list_price = new ArrayList<>();
        //1.获取一个作为标准
        SupplierGoodsMd supplierGoodsMdFirst = list.get(0);
        double price_first = Double.parseDouble(supplierGoodsMdFirst.getGoodsPrice());


        //2.将配送中心的报价查出来
//        double pszx_price = -1d;
        SupplierGoods pszx_supplierGoods = supplierGoodsService.getById(supplierGoodsMdFirst.getSupplierGoodsId());
        if (CommonUtils.isNumberType(pszx_supplierGoods.getGoodsPrice())){
           double pszx_price = Double.parseDouble(pszx_supplierGoods.getGoodsPrice());
            list_price.add(pszx_price);
        }else{ //如果不是数值---那么就更新他,并赋值给

        }
        //3.将所有门店的单独报价都查出来---有可能是空的
        List<SupplierGoodsMd> list_all_suppliergoodsmd = supplierGoodsMdService.list(new LambdaQueryWrapper<SupplierGoodsMd>().eq(SupplierGoodsMd::getSupplierGoodsId, supplierGoodsMdFirst.getSupplierGoodsId()));
        list_all_suppliergoodsmd.forEach(item ->{
            list_price.add(Double.parseDouble(item.getGoodsPrice()));
        });
        System.out.println(list_price);
       //4.判断所有的是否一致
        boolean everyMatch = list_price.stream().allMatch(price -> Objects.equals(price, price_first));

        if (everyMatch){
            //删除针对门店的值
            boolean b = supplierGoodsMdService.removeBatchByIds(list_all_suppliergoodsmd);
            //给配送中心更新价格
            supplierGoodsService.update(new LambdaUpdateWrapper<SupplierGoods>()
                    .set(SupplierGoods::getGoodsPrice, price_first+"")
                    .eq(SupplierGoods::getId, pszx_supplierGoods.getId()));

//            if (pszx_price == -1 ){ //等于-1,那么就进行更新
//                pszx_supplierGoods.setGoodsPrice(price_first+"");
//                //进行更新
//                supplierGoodsService.update(new LambdaUpdateWrapper<SupplierGoods>()
//                        .set(SupplierGoods::getGoodsPrice, price_first+"")
//                        .eq(SupplierGoods::getId, pszx_supplierGoods.getId()));
//            }
        }
        return  Result.success();
    }
}




























