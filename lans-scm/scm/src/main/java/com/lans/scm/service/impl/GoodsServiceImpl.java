package com.lans.scm.service.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.*;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.common.MaterialTypes;
import com.lans.scm.json.mobile.SupplierGoodsShopBean;
import com.lans.scm.mapper.SupplierMapper;
import com.lans.scm.service.*;
import com.lans.scm.mapper.GoodsMapper;
import com.lans.scm.util.LansTools;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * @author HP
 * @description 针对表【goods】的数据库操作Service实现
 * @createDate 2024-02-04 16:12:52
 */
@Service
public class GoodsServiceImpl extends ServiceImpl<GoodsMapper, Goods> implements GoodsService {
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    GoodstypeService goodstypeService;
    @Autowired
    GoodsListService goodsListService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    DeptService deptService;
    @Autowired
    RoleService roleService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    UserService userService;
    @Autowired
    GoodsDaycareService goodsDaycareService;
    @Autowired
    SupplierGoodsMdService supplierGoodsMdService;

    @Autowired
    InventoryItemsService inventoryItemsService;


    @Override
    public void addAttr(Goods goods) {
        //1.查询单位
        List<GoodsUnit> list_units = goodsUnitService.queryListUnits(goods.getId());
        goods.setList_units(list_units);
        //2.查询类别
        Goodstype goodstype = goodstypeService.getOne(new QueryWrapper<Goodstype>().eq("id", goods.getGoodsTypeId()));
        goods.setGoodsType(goodstype != null ? goodstype.getName() : "未知类别");
    }



    @Override
    public void addBaseAttr(Goods goods) {
//        Unit unit_order = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.ORDER.getType());
//        goods.setUnit_order(unit_order.getName());
        Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
        goods.setUnit_base(unit_base.getName());
    }

    /**
     * 门店使用
     * 配送中心使用
     */
    @Override
    public void addCartAttr_md(List<Goods> list_goods, int uid) {

        if (list_goods.isEmpty()) {
            return;
        }
        //获取门店
        Dept dept_md = deptService.queryMdByUid(uid);
        if (dept_md == null) {
            return;
        }
        int mdId = dept_md.getId();
        //获取收藏列表
        List<Integer> list_favoutire_md_goodsIds = goodsListService.list(new QueryWrapper<GoodsList>().eq("uid", uid)).stream().map(GoodsList::getGoodsId).toList();
        //获取配送中心
        Supplier supplier_pszx = supplierService.getPszx(list_goods.get(0).getEnterpriseId());

        for (Goods goods : list_goods) {

//            Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
//            goods.setUnit_base(unit_base.getName());
//            goods.setRatio(1);

            if (goods.isMultiUnit()){
                List<GoodsUnit> list_units = goodsUnitService.queryListUnits(goods.getId());
                GoodsUnit unit_base = list_units.stream().filter(item -> item.getType() == GoodsUnitType.BASE.getType()).findFirst().get();
                goods.setUnit_base(unit_base.getBaseUnitName());
//                goods.setOrderUnitId(unit_base.getUnitId());//设置订货单位id
                goods.setList_units(list_units);
                goods.setRatio(unit_base.getRatio());

            }else{
                Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
                goods.setUnit_base(unit_base.getName());
                goods.setRatio(unit_base.getRatio());
//                goods.setOrderUnitId(unit_base.getId());
            }




//            Unit unit_order = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.ORDER.getType());
//            goods.setUnit_order(unit_order.getName());
//
//            Unit unit_ys = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.WEIGHT.getType());
//            goods.setUnit_ys(unit_ys.getName());
//
//
//            float ratio = new BigDecimal(unit_order.getRatio() + "").divide(new BigDecimal(unit_ys.getRatio() + ""), 2, RoundingMode.HALF_UP).floatValue();
//            goods.setRatio(ratio);

            if (goods.getGoodsTypeId() != null) {
                Goodstype goodstype_1 = goodstypeService.getUpperGoodsType(goods.getGoodsTypeId());
                goods.setGoodsType(goodstype_1 != null ? goodstype_1.getName() : "未知类别");
            } else {
                goods.setGoodsType("未知类别");
            }

            //设置是否收藏了
            goods.setFavourite(list_favoutire_md_goodsIds.contains(goods.getId()));
            //是否是配送中心商品---还有配送中心下单呢---配送中心下单就不需要这个了
            boolean isPszxGl = supplierGoodsService.isPszxGlExcludeMd(supplier_pszx.getId(), mdId, goods.getId());
            goods.setPszxgoods(isPszxGl);
            //是否是日配
            goods.setDaycare(isDayCare(mdId, goods));
        }

        //查询价格---
        for (Goods goods : list_goods) {
                //查找---可以供货的
                //查找有没有针对他自己门店的价格--内部针对不同门店---已设置价格

            SupplierGoodsShopBean supplierGoodsShopBean = supplierGoodsService.getMdSupplierGoodsByGoodsIdSupplierId(goods.isPszxgoods(), supplier_pszx.getId(), goods.getId(), dept_md.getId());

            if (supplierGoodsShopBean != null) {
                //查询供应商名称
                Supplier supplier = supplierService.getById(supplierGoodsShopBean.getSupplierid());
                goods.setSupplierId(supplier.getId());
                goods.setSupplierName(supplier.getSupplierName());
                goods.setPrice(supplierGoodsShopBean.getGoodsPrice());
            } else {
                goods.setPrice("0");
            }
        }

    }

    /**
     * 配送中心使用
     */
    @Override
    public void addCartAttr_pszx(List<Goods> list_goods, int uid) {
        if (list_goods.isEmpty()) {
            return;
        }
        //获取收藏列表
        List<Integer> list_favoutire_md_goodsIds = goodsListService.list(new QueryWrapper<GoodsList>().eq("uid", uid)).stream().map(GoodsList::getGoodsId).toList();
        for (Goods goods : list_goods) {
//            Unit unit_order = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.ORDER.getType());
//            goods.setUnit_order(unit_order.getName());
//
//            Unit unit_ys = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.WEIGHT.getType());
//            goods.setUnit_ys(unit_ys.getName());

//            float ratio = new BigDecimal(unit_order.getRatio() + "").divide(new BigDecimal(unit_ys.getRatio() + ""), 2, RoundingMode.HALF_UP).floatValue();
//            goods.setRatio(ratio);

            Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
            goods.setUnit_base(unit_base.getName());
            goods.setRatio(unit_base.getRatio());




            if (goods.getGoodsTypeId() != null) {
                Goodstype goodstype_1 = goodstypeService.getUpperGoodsType(goods.getGoodsTypeId());
                goods.setGoodsType(goodstype_1 != null ? goodstype_1.getName() : "未知类别");
            } else {
                goods.setGoodsType("未知类别");
            }

            //设置是否收藏了
            goods.setFavourite(list_favoutire_md_goodsIds.contains(goods.getId()));
            goods.setDaycare(false);//配送中心,没有日配一说

        }
        //查询价格--查询的是总部供应商的价格
        for (Goods goods : list_goods) {
            SupplierGoods supplierGoods = supplierGoodsService.getZbSupplierGoodsByGoodsIdSupplierId(uid, goods.getId());

            if (supplierGoods != null) {
                goods.setPrice(supplierGoods.getGoodsPrice());//这里的价格是总部供应商的价格
            } else {
                goods.setPrice("0");
            }
        }
    }

//    @Override
//    public void setUnitAndRatio(Goods goods) {
////        Unit unit_order = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.ORDER.getType());
////        Unit unit_weight = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.WEIGHT.getType());
////        goods.setUnit_order(unit_order.getName());
////        goods.setUnit_weight(unit_weight.getName());
////
////
////        float ratio = new BigDecimal(unit_order.getRatio() + "").divide(new BigDecimal(unit_weight.getRatio() + ""), 2, RoundingMode.HALF_UP).floatValue();
////        goods.setRatio(ratio);
//
//
//        Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
//        goods.setUnit_base(unit_base.getName());
//        goods.setRatio(unit_base.getRatio());
//
//
//
//    }

    @Override
    public boolean isDayCare(int mdId, Goods goods) {
        GoodsDaycare bean = goodsDaycareService.getOneOpt(new LambdaQueryWrapper<GoodsDaycare>().eq(GoodsDaycare::getDeptId, mdId).eq(GoodsDaycare::getGoodsId, goods.getId())).orElse(null);
        if (bean != null) {
            return bean.isDaycare();
        } else {
            return goods.isDaycare();
        }
    }

    @Override
    public List<Goods> listBygoodsNameDim(String goodsName, int enterpriseId) {
        List<Goods> list = list(new QueryWrapper<Goods>()
                .eq("enterpriseId", LansTools.getEnterPriseId())
                .like("name", goodsName));
        list.forEach(goods -> {
            //获取单位
//            Unit unit_order = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.ORDER.getType());
//            Unit unit_weight = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.WEIGHT.getType());
//            goods.setUnit_curr(unit_order.getName());
//            goods.setUnit_weight(unit_weight.getName());


            Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
            goods.setUnit_base(unit_base.getName());

//            Goodstype goodstype = goodstypeService.getById(goods.getGoodsTypeId());
//            if (goods.getGoodsTypeId() != null) {
//                goods.setGoodsType(goodstype.getName());
//            }
        });
        return list;
    }

//    @Override
//    public List<Goods> listBygoodsNameDimWithTypeName(String goodsName, int enterpriseId) {
//        List<Goods> list = list(new QueryWrapper<Goods>()
//                .eq("enterpriseId", LansTools.getEnterPriseId())
//                .like("name", goodsName));
//        list.forEach(goods -> {
//            Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
//            goods.setUnit_base(unit_base.getName());
//            Goodstype goodstype = goodstypeService.getById(goods.getGoodsTypeId());
//            if (goods.getGoodsTypeId() != null) {
//                goods.setGoodsType(goodstype.getName());
//            }
//        });
//        return list;
//    }

    @Override
    public List<InventoryItems> listInventoryItemsBygoodsNameDim(String goodsName, Integer mdId, int enterpriseId) {
        //1.先查询goods
        List<Goods> list_goods = listBygoodsNameDim(goodsName, enterpriseId);
        if (!list_goods.isEmpty()) {
            //查找仓库中货品
            List<Integer> list_goodsIds = list_goods.stream().map(Goods::getId).toList();
            List<InventoryItems> list_md_inventoryItems = inventoryItemsService.list(new LambdaQueryWrapper<InventoryItems>()
                    .eq(InventoryItems::getDeptId, mdId)
                    .eq(InventoryItems::isDaycare, false)//日配的过滤掉
                    .in(InventoryItems::getGoodsId, list_goodsIds));
            if (!list_md_inventoryItems.isEmpty()) {
                for (InventoryItems inventoryItem : list_md_inventoryItems) {
                    Goods goods = list_goods.stream().filter(goods1 -> goods1.getId().longValue() == inventoryItem.getGoodsId()).findFirst().get();
                    inventoryItem.setGoodsName(goods.getName());
                    inventoryItem.setGoodsSpec(goods.getSpec());
                    inventoryItem.setGoodsUnit(goods.getUnit_base());
                }

            }
            return list_md_inventoryItems;

        }
        return new ArrayList<>();
    }

}




