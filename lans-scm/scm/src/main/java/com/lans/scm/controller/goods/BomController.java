package com.lans.scm.controller.goods;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.BomItemType;
import com.lans.scm.common.EnterpriseType;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.common.MaterialTypes;
import com.lans.scm.common.SaleTypes;
import com.lans.scm.json.BomCreateGoodsReq;
import com.lans.scm.json.BomImportItem;
import com.lans.scm.json.BomImportReq;
import com.lans.scm.json.BomImportResp;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.PinyinHelperUtils;
import com.lans.scm.util.Result;
import com.lans.scm.util.UUIDUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
    @Autowired
    UnitService unitService;
    @Autowired
    GoodstypeService goodstypeService;
    @Autowired
    EnterpriseService enterpriseService;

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
        //企业类型(所属行业)---用户登录时回填,兜底查企业表
        User user = LansTools.getUser();
        Integer enterpriseType = user == null ? null : user.getEnterpriseType();
        if (enterpriseType == null) {
            Enterprise enterprise = enterpriseService.getById(enterPriseId);
            if (enterprise != null) {
                enterpriseType = enterprise.getEnterpriseType();
            }
        }
        boolean isCanyin = enterpriseType != null && enterpriseType == EnterpriseType.CANYIN;

        //===== 写库前校验---避免提前return时已执行的写操作不被回滚 =====
        List<BomItem> list_items = bom.getList_items();
        if (list_items == null) {
            list_items = new ArrayList<>();
            bom.setList_items(list_items);
        }
        for (int i = 0; i < list_items.size(); i++) {
            BomItem item = list_items.get(i);
            int rowNum = i + 1;
            if (item == null) {
                return Result.error("第" + rowNum + "行BOM项不能为空");
            }
            if (item.getCount() == null || item.getCount().compareTo(BigDecimal.ZERO) <= 0) {
                return Result.error("第" + rowNum + "行净料量必须大于0");
            }
            //默认值:净料率100,属性主料
            if (item.getNetRate() == null) {
                item.setNetRate(new BigDecimal("100"));
            }
            if (item.getType() == null) {
                item.setType(BomItemType.MAIN);
            }
            if (!BomItemType.isValid(item.getType())) {
                return Result.error("第" + rowNum + "行属性不合法");
            }
            if (isCanyin) {
                BigDecimal netRate = item.getNetRate();
                if (netRate == null || netRate.compareTo(BigDecimal.ZERO) <= 0 || netRate.compareTo(new BigDecimal("100")) > 0) {
                    return Result.error("第" + rowNum + "行净料率必须填写且介于0~100之间");
                }
                //毛料量 = 净料量 / (净料率/100)
                BigDecimal ratio = netRate.divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP);
                item.setRawCount(item.getCount().divide(ratio, 2, RoundingMode.HALF_UP));
            }
        }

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
     * 导入 Excel 解析后的 BOM 数据
     * 说明:
     * 1.菜名与原料名称都需在 goods(同企业未删除)中精准匹配,缺失则返回缺失名单由前端弹窗创建
     * 2.菜名对应货品自动补充自加工属性(materialTypes 含 1)
     * 3.同一菜品已有 BOM 时整体替换为该菜品本次导入的 BOM
     */
    @PostMapping("import")
    @Transactional(rollbackFor = Exception.class)
    public Result importBom(@RequestBody BomImportReq req) {
        int enterpriseId = LansTools.getEnterPriseId();

        //===== 第一遍:全量校验---此阶段不写库 =====
        //1.基础校验
        if (req == null || req.getList_items() == null || req.getList_items().isEmpty()) {
            return Result.error("导入数据不能为空");
        }
        List<BomImportItem> list_submit = req.getList_items();
        Set<String> set_dishNames = new LinkedHashSet<>();
        Set<String> set_allNames = new LinkedHashSet<>();
        for (int i = 0; i < list_submit.size(); i++) {
            BomImportItem item = list_submit.get(i);
            int rowNum = i + 1;
            if (item == null || StrUtil.isEmptyIfStr(item.getGoodsName())) {
                return Result.error("第" + rowNum + "行菜名不能为空");
            }
            if (StrUtil.isEmptyIfStr(item.getMaterialName())) {
                return Result.error("第" + rowNum + "行原料名称不能为空");
            }
            if (item.getCount() != null && item.getCount().compareTo(BigDecimal.ZERO) <= 0) {
                return Result.error("第" + rowNum + "行份量必须大于0");
            }
            String goodsName = item.getGoodsName().trim();
            String materialName = item.getMaterialName().trim();
            item.setGoodsName(goodsName);
            item.setMaterialName(materialName);
            if (item.getCount() == null) {
                item.setCount(BigDecimal.ONE);
            }
            set_dishNames.add(goodsName);
            set_allNames.add(goodsName);
            set_allNames.add(materialName);
        }

        //2.货品匹配---精准名称,同企业未删除,同名多条取id最小的一条
        Map<String, Goods> map_goods = new HashMap<>();
        List<String> list_missing = new ArrayList<>();
        for (String name : set_allNames) {
            List<Goods> list_goods = goodsService.lambdaQuery()
                    .eq(Goods::getName, name)
                    .eq(Goods::getEnterpriseId, enterpriseId)
                    .eq(Goods::getDeleteStatus, 0)
                    .orderByAsc(Goods::getId)
                    .list();
            if (list_goods.isEmpty()) {
                list_missing.add(name);
            } else {
                map_goods.put(name, list_goods.get(0));
            }
        }
        Map<String, BomCreateGoodsReq> map_create = new HashMap<>();
        if (!list_missing.isEmpty()) {
            List<BomCreateGoodsReq> list_create = req.getList_create_goods();
            //未携带创建信息---返回缺失名单,由前端弹窗让用户选择类别与基础单位后确认创建
            if (list_create == null || list_create.isEmpty()) {
                return Result.success(BomImportResp.missing(list_missing));
            }
            for (BomCreateGoodsReq createGoods : list_create) {
                if (createGoods == null || StrUtil.isEmptyIfStr(createGoods.getGoodsName())) {
                    continue;
                }
                map_create.put(createGoods.getGoodsName().trim(), createGoods);
            }
            List<String> list_incomplete = new ArrayList<>();
            for (String goodsName : list_missing) {
                BomCreateGoodsReq createGoods = map_create.get(goodsName);
                if (createGoods == null || createGoods.getUnitId() == null || createGoods.getGoodsTypeId() == null) {
                    list_incomplete.add(goodsName);
                }
            }
            if (!list_incomplete.isEmpty()) {
                return Result.error("请为缺失的货品选择类别与基础单位：" + String.join("、", list_incomplete));
            }
            for (String goodsName : list_missing) {
                BomCreateGoodsReq createGoods = map_create.get(goodsName);
                if (unitService.getById(createGoods.getUnitId()) == null) {
                    return Result.error("基础单位不存在：" + goodsName);
                }
                if (goodstypeService.getById(createGoods.getGoodsTypeId()) == null) {
                    return Result.error("类别不存在：" + goodsName);
                }
            }
        }

        //===== 第二遍:统一写库 =====
        //1.创建缺失货品---类同资料库新增货品:名称/企业id/随机编码/简拼/类别/状态,并绑定基础单位;菜名货品带自加工属性
        for (String goodsName : list_missing) {
            BomCreateGoodsReq createGoods = map_create.get(goodsName);
            Goodstype goodsType = goodstypeService.getById(createGoods.getGoodsTypeId());
            Goods goods = new Goods();
            goods.setName(goodsName);
            goods.setEnterpriseId(enterpriseId);
            goods.setCode(UUIDUtils.generateUuid(6));
            goods.setJp(PinyinHelperUtils.getPinYinHeadChar(goodsName));
            goods.setGoodsTypeId(goodsType.getId());
            goods.setGoodsTypePath(goodsType.getPath());
            goods.setDeleteStatus(0);
            goods.setStatus(1);
            goods.setSaleType(SaleTypes.CCP);
            goods.setMultiUnit(false);
            goods.setSn(false);
            if (set_dishNames.contains(goodsName)) {
                goods.setMaterialTypes(MaterialTypes.PROCESSSELF + "");
            }
            goodsService.save(goods);

            GoodsUnit goodsUnit = new GoodsUnit();
            goodsUnit.setGoodId(goods.getId());
            goodsUnit.setUnitBaseId(createGoods.getUnitId());
            goodsUnit.setUnitId(createGoods.getUnitId());
            goodsUnit.setRatio(BigDecimal.ONE);
            goodsUnit.setType(GoodsUnitType.BASE.getType());
            goodsUnitService.save(goodsUnit);

            map_goods.put(goodsName, goods);
        }

        //2.菜品补充自加工属性---已有则不动,为空设为"1",已有其他属性则前置"1,"
        for (String goodsName : set_dishNames) {
            Goods goods = map_goods.get(goodsName);
            String materialTypes = goods.getMaterialTypes();
            if (StrUtil.isEmptyIfStr(materialTypes)) {
                goods.setMaterialTypes(MaterialTypes.PROCESSSELF + "");
                goodsService.updateById(goods);
                continue;
            }
            boolean hasSelf = Arrays.stream(materialTypes.split(","))
                    .map(String::trim)
                    .anyMatch(type -> (MaterialTypes.PROCESSSELF + "").equals(type));
            if (!hasSelf) {
                goods.setMaterialTypes(MaterialTypes.PROCESSSELF + "," + materialTypes);
                goodsService.updateById(goods);
            }
        }

        //3.按菜品分组写入BOM---替换该菜品原有BOM(同 saveOrUpdate:删除旧 bom/bom_item 及可替换物)
        Map<String, List<BomImportItem>> map_dish_items = new LinkedHashMap<>();
        for (BomImportItem item : list_submit) {
            map_dish_items.computeIfAbsent(item.getGoodsName(), key -> new ArrayList<>()).add(item);
        }
        int count = 0;
        for (Map.Entry<String, List<BomImportItem>> entry : map_dish_items.entrySet()) {
            Goods dishGoods = map_goods.get(entry.getKey());
            //删除旧bom及bom_item
            List<Bom> list_old = bomService.list(new LambdaQueryWrapper<Bom>()
                    .eq(Bom::getGoodsId, Long.valueOf(dishGoods.getId()))
                    .eq(Bom::getEnterpriseId, enterpriseId));
            if (!list_old.isEmpty()) {
                List<Integer> list_old_ids = list_old.stream().map(Bom::getId).toList();
                bomItemService.remove(new LambdaQueryWrapper<BomItem>().in(BomItem::getPid, list_old_ids));
                bomService.removeByIds(list_old_ids);
            }
            //删除旧可替换物
            goodsBomReplaceService.remove(new LambdaQueryWrapper<GoodsBomReplace>()
                    .eq(GoodsBomReplace::getGoodsBomId, dishGoods.getId()));

            Bom bom = new Bom();
            bom.setGoodsId(Long.valueOf(dishGoods.getId()));
            bom.setEnterpriseId(enterpriseId);
            bomService.save(bom);
            for (BomImportItem item : entry.getValue()) {
                Goods materialGoods = map_goods.get(item.getMaterialName());
                BomItem bomItem = new BomItem();
                bomItem.setPid(bom.getId());
                bomItem.setGoodsId(Long.valueOf(materialGoods.getId()));
                bomItem.setCount(item.getCount());
                bomItem.setHasReplace(false);
                bomItemService.save(bomItem);
            }
            count++;
        }
        return Result.success(BomImportResp.success(count));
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

























