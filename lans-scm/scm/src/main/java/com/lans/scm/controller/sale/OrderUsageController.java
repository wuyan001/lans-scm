package com.lans.scm.controller.sale;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.common.SaleTypes;
import com.lans.scm.json.OrderUsageCreateGoodsReq;
import com.lans.scm.json.OrderUsageImportReq;
import com.lans.scm.json.OrderUsageImportResp;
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
import java.time.LocalDate;
import java.util.*;

/**
 * 成本管控
 * 说明:
 * 1.列表查询按企业隔离,支持销售日期范围与菜品名称过滤
 * 2.导入时先全量校验菜品名称在资料库(同企业)中存在,存在缺失则整体退出并报告缺失名单
 * 3.重复判定口径: goodsId + enterpriseId + saleDate,命中则覆盖旧的主表及明细
 * 4.依据菜品 BOM 展开到叶子物料生成 item_usage_detail 理论耗用量;找不到 BOM 时主表照常保存,明细为空
 */
@RestController
@RequestMapping("/orderUsage")
public class OrderUsageController {
    @Autowired
    ItemUsageService itemUsageService;
    @Autowired
    ItemUsageDetailService itemUsageDetailService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    BomService bomService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    UnitService unitService;
    @Autowired
    GoodstypeService goodstypeService;

    /**
     * 列表---分页
     * 销售日期范围(任一为空则不加日期条件) + 菜品名称模糊
     */
    @GetMapping("/list")
    public Result list(int currentPage, int pageSize, LocalDate startDate, LocalDate endDate, String goodsName) {
        User user = LansTools.getUser();

        int enterpriseId = LansTools.getEnterPriseId();
        LambdaQueryWrapper<ItemUsage> wrapper = new LambdaQueryWrapper<ItemUsage>()
                .eq(ItemUsage::getEnterpriseId, enterpriseId);
        if (startDate != null && endDate != null) {
            wrapper.between(ItemUsage::getSaleDate, startDate, endDate);
        }
        if (!StrUtil.isEmptyIfStr(goodsName)) {
            wrapper.like(ItemUsage::getGoodsName, goodsName);
        }
        //1.判断是否是门店的
        if (user.getMdId() != null){
            wrapper.eq(ItemUsage::getMdId, user.getMdId());
        }
        wrapper.orderByDesc(ItemUsage::getSaleDate).orderByAsc(ItemUsage::getId);
        Page<ItemUsage> page = itemUsageService.page(new Page<>(currentPage, pageSize), wrapper);
        return Result.success(page);
    }

    /**
     * 查询该销售日期是否已有销售数据---按 企业+销售日期 判断
     */
    @GetMapping("/checkDate")
    public Result checkDate(LocalDate saleDate) {
        if (saleDate == null) {
            return Result.success(false);
        }
        int enterpriseId = LansTools.getEnterPriseId();
        long count = itemUsageService.lambdaQuery()
                .eq(ItemUsage::getEnterpriseId, enterpriseId)
                .eq(ItemUsage::getSaleDate, java.sql.Date.valueOf(saleDate))
                .count();
        return Result.success(count > 0);
    }

    /**
     * 查询某条菜品销售记录的理论耗用明细(item_usage_detail)
     */
    @GetMapping("/details")
    public Result details(Long usageId) {
        if (usageId == null) {
            return Result.error("usageId不能为空");
        }
        int enterpriseId = LansTools.getEnterPriseId();
        ItemUsage usage = itemUsageService.getById(usageId);
        if (usage == null || usage.getEnterpriseId() == null || usage.getEnterpriseId() != enterpriseId) {
            return Result.error("记录不存在或无权查看");
        }
        List<ItemUsageDetail> list_detail = itemUsageDetailService.lambdaQuery()
                .eq(ItemUsageDetail::getUsageId, usageId)
                .orderByAsc(ItemUsageDetail::getId)
                .list();
        return Result.success(list_detail);
    }

    /**
     * 导入 Excel 解析后的菜品销售数据
     */
    @PostMapping("/import")
    @Transactional(rollbackFor = Exception.class)
    public Result importData(@RequestBody OrderUsageImportReq req) {
        int enterpriseId = LansTools.getEnterPriseId();

        //===== 第一遍:全量校验---此阶段不写库 =====
        //1.基础校验
        if (req == null || req.getSaleDate() == null) {
            return Result.error("请选择销售日期");
        }
        List<ItemUsage> list_submit = req.getList_items();
        if (list_submit == null || list_submit.isEmpty()) {
            return Result.error("导入数据不能为空");
        }
        for (ItemUsage item : list_submit) {
            if (StrUtil.isEmptyIfStr(item.getGoodsName())) {
                return Result.error("菜品名称不能为空");
            }
        }

        //2.该日期已有数据校验---按 企业+销售日期 判断,已有数据时必须明确选择增加(add)或替换(replace)
        Date saleDate = java.sql.Date.valueOf(req.getSaleDate());
        boolean dateHasData = itemUsageService.lambdaQuery()
                .eq(ItemUsage::getEnterpriseId, enterpriseId)
                .eq(ItemUsage::getSaleDate, saleDate)
                .count() > 0;
        String importMode = req.getImportMode();
        if (dateHasData && !"add".equals(importMode) && !"replace".equals(importMode)) {
            return Result.error("该销售日期已存在销售数据，请选择增加或替换");
        }

        //3.菜品匹配---精准名称,同企业未删除,同名多条取id最小的一条
        Map<String, Goods> map_goods = new HashMap<>();
        List<String> list_missing = new ArrayList<>();
        for (ItemUsage item : list_submit) {
            String goodsName = item.getGoodsName().trim();
            if (map_goods.containsKey(goodsName) || list_missing.contains(goodsName)) {
                continue;
            }
            List<Goods> list_goods = goodsService.lambdaQuery()
                    .eq(Goods::getName, goodsName)
                    .eq(Goods::getEnterpriseId, enterpriseId)
                    .eq(Goods::getDeleteStatus, 0)
                    .orderByAsc(Goods::getId)
                    .list();
            if (list_goods.isEmpty()) {
                list_missing.add(goodsName);
            } else {
                map_goods.put(goodsName, list_goods.get(0));
            }
        }
        Map<String, OrderUsageCreateGoodsReq> map_create = new HashMap<>();
        if (!list_missing.isEmpty()) {
            List<OrderUsageCreateGoodsReq> list_create = req.getList_create_goods();
            //未携带创建信息---返回缺失名单,由前端弹窗让用户选择类别与基础单位后确认创建
            if (list_create == null || list_create.isEmpty()) {
                return Result.success(OrderUsageImportResp.missing(list_missing));
            }
            for (OrderUsageCreateGoodsReq createGoods : list_create) {
                if (createGoods == null || StrUtil.isEmptyIfStr(createGoods.getGoodsName())) {
                    continue;
                }
                map_create.put(createGoods.getGoodsName().trim(), createGoods);
            }
            List<String> list_incomplete = new ArrayList<>();
            for (String goodsName : list_missing) {
                OrderUsageCreateGoodsReq createGoods = map_create.get(goodsName);
                if (createGoods == null || createGoods.getUnitId() == null || createGoods.getGoodsTypeId() == null) {
                    list_incomplete.add(goodsName);
                }
            }
            if (!list_incomplete.isEmpty()) {
                return Result.error("请为缺失的货品选择类别与基础单位：" + String.join("、", list_incomplete));
            }
            for (String goodsName : list_missing) {
                OrderUsageCreateGoodsReq createGoods = map_create.get(goodsName);
                if (unitService.getById(createGoods.getUnitId()) == null) {
                    return Result.error("基础单位不存在：" + goodsName);
                }
                if (goodstypeService.getById(createGoods.getGoodsTypeId()) == null) {
                    return Result.error("类别不存在：" + goodsName);
                }
            }
        }

        //===== 第二遍:统一写库 =====
        //3.创建缺失货品---类同资料库新增货品:名称/企业id/随机编码/简拼/类别/状态,并绑定基础单位
        for (String goodsName : list_missing) {
            OrderUsageCreateGoodsReq createGoods = map_create.get(goodsName);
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

        //4.按导入方式处理旧数据---add:直接追加不删旧数据; replace:删除该日期(企业+销售日期)已有主表及明细后重新插入
        if ("replace".equals(importMode)) {
            List<ItemUsage> list_old = itemUsageService.lambdaQuery()
                    .eq(ItemUsage::getEnterpriseId, enterpriseId)
                    .eq(ItemUsage::getSaleDate, saleDate)
                    .list();
            if (!list_old.isEmpty()) {
                List<Long> list_old_ids = list_old.stream().map(ItemUsage::getId).toList();
                itemUsageDetailService.lambdaUpdate()
                        .in(ItemUsageDetail::getUsageId, list_old_ids)
                        .remove();
                itemUsageService.removeByIds(list_old_ids);
            }
        }

        //5.写入新数据
        User user = LansTools.getUser();
        Integer mdId = user == null ? null : user.getMdId();
        int count = 0;
        for (ItemUsage item : list_submit) {
            Goods goods = map_goods.get(item.getGoodsName().trim());
            ItemUsage usage = new ItemUsage();
            usage.setEnterpriseId(enterpriseId);
            usage.setMdId(mdId);
            usage.setSaleDate(saleDate);
            usage.setGoodsId(goods.getId());
            usage.setGoodsName(goods.getName());
            usage.setSaleCount(defaultZero(item.getSaleCount()));
            usage.setSaleAmount(defaultZero(item.getSaleAmount()));
            usage.setGoodsIncome(defaultZero(item.getGoodsIncome()));
            usage.setGoodsDiscount(defaultZero(item.getGoodsDiscount()));
            itemUsageService.save(usage);
            count++;

            //6.依据BOM生成理论耗用明细---找不到BOM时明细为空,主表已保存
            List<BomItem> list_bom_items = bomService.listNestedProcessItemsByGoodsId(goods.getId());
            if (list_bom_items == null || list_bom_items.isEmpty()) {
                continue;
            }
            Map<Long, BigDecimal> map_leaf_ratio = new LinkedHashMap<>();
            Set<Long> set_path = new HashSet<>();
            set_path.add(Long.valueOf(goods.getId()));
            collectLeafRatio(list_bom_items, BigDecimal.ONE, map_leaf_ratio, set_path);

            List<ItemUsageDetail> list_detail = new ArrayList<>();
            for (Map.Entry<Long, BigDecimal> entry : map_leaf_ratio.entrySet()) {
                Long leaf_goodsId = entry.getKey();
                BigDecimal ratio = entry.getValue();
                Goods leaf_goods = goodsService.getById(leaf_goodsId.intValue());
                ItemUsageDetail detail = new ItemUsageDetail();
                detail.setUsageId(usage.getId());
                detail.setGoodsId(leaf_goodsId.intValue());
                detail.setGoodsName(leaf_goods == null ? "" : leaf_goods.getName());
                detail.setUnit(getBaseUnitName(leaf_goodsId.intValue()));
                detail.setBomRatio(ratio.setScale(6, RoundingMode.HALF_UP));
                detail.setTheoryCount(usage.getSaleCount().multiply(ratio).setScale(2, RoundingMode.HALF_UP));
                list_detail.add(detail);
            }
            if (!list_detail.isEmpty()) {
                itemUsageDetailService.saveBatch(list_detail);
            }
        }
        return Result.success(OrderUsageImportResp.success(count));
    }

    /**
     * 递归展开BOM到叶子物料---累计比例=路径各级比例累乘,同一叶子按goodsId累加比例
     * set_path记录当前路径上的货品id,防止自引用死循环
     */
    private void collectLeafRatio(List<BomItem> list_items, BigDecimal parentRatio,
                                  Map<Long, BigDecimal> map_leaf_ratio, Set<Long> set_path) {
        for (BomItem bomItem : list_items) {
            if (bomItem.getGoodsId() == null) {
                continue;
            }
            BigDecimal count = bomItem.getCount() == null ? BigDecimal.ZERO : bomItem.getCount();
            BigDecimal ratio = parentRatio.multiply(count);
            Long goodsId = bomItem.getGoodsId();
            boolean hasChild = bomItem.getList_items() != null && !bomItem.getList_items().isEmpty();
            if (hasChild && !set_path.contains(goodsId)) {
                set_path.add(goodsId);
                collectLeafRatio(bomItem.getList_items(), ratio, map_leaf_ratio, set_path);
                set_path.remove(goodsId);
            } else {
                BigDecimal old = map_leaf_ratio.get(goodsId);
                map_leaf_ratio.put(goodsId, old == null ? ratio : old.add(ratio));
            }
        }
    }

    private BigDecimal defaultZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /**
     * 取货品的基础单位名称
     * Goods.unit_base 是非表字段,getById 不会填充,必须按 goods_unit 表查基础单位
     */
    private String getBaseUnitName(Integer goodsId) {
        if (goodsId == null) {
            return "";
        }
        Unit unit_base = goodsUnitService.findUnitByType(goodsId, GoodsUnitType.BASE.getType());
        return unit_base == null ? "" : unit_base.getName();
    }
}
