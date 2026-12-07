package com.lans.scm.controller.mobile.xcx;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.json.mobile.SupplierGoodsShopBean;
import com.lans.scm.service.*;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Iterator;
import java.util.List;

@RestController
@RequestMapping("xcx/suppliergoods/")
public class SupplierGoodsXcxController {

    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    GoodsUnitService goodsUnitService;


    /**
     * 获取供应商的供货清单，携带着最新价格
     */
    @RequestMapping("listSupplierGoods")
    public Result listSupplierGoods(int supplierId){
        //2.获取供应商的供货清单
        List<SupplierGoods> list_suppliergoods = supplierGoodsService.list(new QueryWrapper<SupplierGoods>().eq("supplierid", supplierId));
        //3.查找商品名称与单位
        Iterator<SupplierGoods> iterator = list_suppliergoods.iterator();
        while (iterator.hasNext()) {
            SupplierGoods goodsSupplier = iterator.next();
            Goods goods = goodsService.getById(goodsSupplier.getGoodsid());
            //过滤掉已删除商品
            if (goods == null) {
                iterator.remove();
                continue;
            }
            //1.设置商品名称
            goodsSupplier.setGoodsName(goods.getName());
            //2.设置商品标准单位
            List<GoodsUnit> list_units = goodsUnitService.queryListUnits(goods.getId());
            list_units.stream().filter(item -> item.getType() == 1).findFirst().ifPresent(goodsUnit -> goodsSupplier.setGoodsBaseUnit(goodsUnit.getBaseUnitName()));
        }
        return  Result.success(list_suppliergoods);
    }

    @PostMapping("/bindPrice")
    @Transactional
    public Result bindPrice(@RequestBody List<SupplierGoods> list){
         //1.直接将供货清单中的价格替换掉
         supplierGoodsService.updateBatchById(list);
         //2.将报价插入新的数据库表中
        return  Result.success();
    }

    /**
     * 给供应商解绑---只是解绑商品--小程序上解绑
     */
    @RequestMapping("/unBindGoods")
    @Transactional
    public Result unBindGoods(int supplierId,long goodsId,int mdId){
        //1.找到原绑定关系---应当只有一个---解绑的也是供应商与商品的关系
        List<SupplierGoodsShopBean> list = supplierGoodsService.listGoodsShopSuppByGoodsIdMdIdSupplierId(goodsId, supplierId, mdId);
        //2.进行解绑---此处解绑--是将当前供应商下的商品解绑---那么其他门店这个供应商也解绑了
        list.forEach(item ->{
            boolean remove = supplierGoodsService.remove(new QueryWrapper<SupplierGoods>().eq("supplierid", item.getSupplierid()).eq("goodsid", item.getGoodsid()));
        });
        //3.解绑后重新绑定
//       supplierService.reBindOrderItemSupplierBySupplierIdMdIdGoodsId(supplierId, goodsId, mdId);
        return Result.success();
   }
}


























