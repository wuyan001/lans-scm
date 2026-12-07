package com.lans.scm.controller.goods;

import com.lans.scm.bean.Goods;
import com.lans.scm.bean.GoodsSaleAttach;
import com.lans.scm.bean.Unit;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.service.GoodsSaleAttachService;
import com.lans.scm.service.GoodsService;
import com.lans.scm.service.GoodsUnitService;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("goodsSaleAttach")
public class GoodsSaleAttachController {
    @Autowired
    private GoodsSaleAttachService goodsSaleAttachService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;


//    @GetMapping("/getAttachSaleGoodsBySaleGoodsId")
//    public Result getAttachSaleGoodsBySaleGoodsId( Long saleGoodsId) {
//        List<GoodsSaleAttach> list_attach_goods = goodsSaleAttachService.lambdaQuery().eq(GoodsSaleAttach::getSaleGoodsId, saleGoodsId).list();
//        list_attach_goods.forEach(item -> {
//            Goods goods = goodsService.getById(item.getAttachGoodsId());
//            item.setAttachGoodsName(goods.getName());
//            item.setAttachGoodsSpec(goods.getSpec());
//            Unit unit_order = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.ORDER.getType());
//            item.setAttachGoodsUnit(unit_order.getName());
//        });
//        return  Result.success(list_attach_goods);
//    }
}
























