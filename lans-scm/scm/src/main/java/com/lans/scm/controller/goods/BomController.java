package com.lans.scm.controller.goods;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.common.MaterialTypes;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("bom")
public class BomController {
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    BomService bomService;
    @Autowired
    BomItemService bomItemService;
    @Autowired
    GoodsBomReplaceService goodsBomReplaceService;

    //右侧搜索物料---进行添加
    @GetMapping("searchGoodsDim")
    public Result searchGoodsDim(String goodsName) {
        int enterPriseId = LansTools.getEnterPriseId();
        List<BomItem> list_result = new ArrayList<>();
        //不搜索成品即可
        List<Goods> list_goods = goodsService.list(new LambdaQueryWrapper<Goods>()
                .eq(Goods::getEnterpriseId, enterPriseId)
                .eq(Goods::isSpuProduct, false)
//                .ne(Goods::getMaterialType, MaterialType.FINALPRODUCT)
                .like(Goods::getName, goodsName));
        list_goods.forEach(goods -> {
            Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
            if (unit != null) {
                goods.setUnit_base(unit.getName());
            }

            //可替换性检查

            BomItem bomItem = new BomItem();
//            bomItem.setCount(1.0);
            bomItem.setGoodsId(Long.valueOf(goods.getId()));
            bomItem.setGoods(goods);
            list_result.add(bomItem);

        });

        return Result.success(list_result);
    }

    //右侧---搜索有bom的goods--然后进行拷贝--拷贝时,会进行搜索---getBomByGoodsId
    @GetMapping("searchBomByGoodsNameDim")
    public Result searchBomByGoodsNameDim(String goodsName) {
        int enterPriseId = LansTools.getEnterPriseId();
        //不搜索成品即可
        List<Goods> list_goods = goodsService.list(new LambdaQueryWrapper<Goods>()
                .eq(Goods::getEnterpriseId, enterPriseId)
                .eq(Goods::isSpuProduct, false)//不能是spu
                //自加工,委外加工都可以
                .and(wrapper -> wrapper.like(Goods::getMaterialTypes, MaterialTypes.PROCESSSELF)
                        .or().like(Goods::getMaterialTypes, MaterialTypes.PROCESSOUT))
//                .ne(Goods::getMaterialType, MaterialType.MATERIAL)//不能是物料
//                .ne(Goods::getMaterialType, MaterialType.SUBSTANCE)//不能是辅料
                .like(Goods::getName, goodsName)
                .apply("EXISTS  (select 1 from bom where goodsId = goods.id)"));
        return Result.success(list_goods);
    }

    //dialog中搜索可替换性的物料使用---只使用goods即可
    @GetMapping("searchGoodsByGoodsNameDim")
    public Result searchGoodsByGoodsNameDim(String goodsName) {
        int enterPriseId = LansTools.getEnterPriseId();
        //不搜索成品即可
        List<Goods> list_goods = goodsService.list(new LambdaQueryWrapper<Goods>()
                .eq(Goods::getEnterpriseId, enterPriseId)
                .eq(Goods::isSpuProduct, false)
                .and(wrapper -> wrapper
                        .notLike(Goods::getMaterialTypes, MaterialTypes.PROCESSSELF)
                        .notLike(Goods::getMaterialTypes, MaterialTypes.PROCESSOUT)
                        .or()
                        .isNull(Goods::getMaterialTypes))

//                .ne(Goods::getMaterialType, MaterialType.FINALPRODUCT)//不能是成品
//                .ne(Goods::getMaterialType, MaterialType.MIDDLEWARE)//不能是半成品
//                .ne(Goods::getMaterialType, MaterialType.OUTWARE)//不能是委外件
                .like(Goods::getName, goodsName));
        list_goods.forEach(goods -> {
            Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
            if (unit != null) {
                goods.setUnit_base(unit.getName());
            }
        });
        return Result.success(list_goods);
    }

    @PostMapping("saveOrUpdate")
    @Transactional(rollbackFor = Exception.class)
    public Result saveOrUpdate(@RequestBody Bom bom) {
        int enterPriseId = LansTools.getEnterPriseId();
        //移除bom----级联移除bomitem
        boolean remove = bomService.remove(new LambdaQueryWrapper<Bom>().eq(Bom::getGoodsId, bom.getGoodsId()).eq(Bom::getEnterpriseId, enterPriseId));
        //移除bom中的可替换性
        boolean remove2 = goodsBomReplaceService.remove(new LambdaQueryWrapper<GoodsBomReplace>().eq(GoodsBomReplace::getGoodsBomId, bom.getGoodsId()));

        //重新插入
        if (!bom.getList_items().isEmpty()) {
            bom.setEnterpriseId(enterPriseId);
            bomService.saveOrUpdate(bom);
            bom.getList_items().forEach(item -> {
                item.setId(null);
                item.setPid(bom.getId());
                List<GoodsBomReplace> list_replace = item.getList_replaces();
                //设置是否有可替换物
                boolean hasReplace = list_replace != null && !list_replace.isEmpty();
                item.setHasReplace(hasReplace);
                item.setGoodsId(Long.valueOf(item.getGoods().getId()));
                bomItemService.save(item);
                //可替换性更新
                if (hasReplace) {
                    list_replace.forEach(replace->{
                        replace.setBomItemId(item.getId());
                    });
                    goodsBomReplaceService.saveOrUpdateBatch(item.getList_replaces());
                }
            });
        }


        return Result.success();
    }

    /**
     * 拷贝bom--搜索bom
     */
    @GetMapping("getBomByGoodsId")
    public Result getBomByGoodsId(long goodsId) {
        List<BomItem> list_items = bomService.listItemsByGoodsId(goodsId);
        //判断是否有可替换性
        list_items.forEach(item -> {
            List<GoodsBomReplace> list_replace = goodsBomReplaceService.list(new LambdaQueryWrapper<GoodsBomReplace>()
                    .eq(GoodsBomReplace::getGoodsBomId, goodsId)
                    .eq(GoodsBomReplace::getGoods1Id, item.getGoodsId()));
            item.setList_replaces(list_replace);
        });
        return Result.success(list_items);
    }

    @GetMapping("getBomReplaceByGoodsBomId")
    public Result getBomReplaceByGoodsBomId(int goodsBomId, int goods1Id) {
        List<GoodsBomReplace> list = goodsBomReplaceService.list(new LambdaQueryWrapper<GoodsBomReplace>().eq(GoodsBomReplace::getGoodsBomId, goodsBomId)
                .eq(GoodsBomReplace::getGoods1Id, goods1Id));

        List<Goods> list_goods = new ArrayList<>();
        list.forEach(item -> {
            Goods goods = goodsService.getById(item.getGoods2Id());
            if (goods != null) {
                Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
                if (unit != null) {
                    goods.setUnit_base(unit.getName());
                }
                list_goods.add(goods);
            }
        });


        return Result.success(list_goods);
    }

}

























