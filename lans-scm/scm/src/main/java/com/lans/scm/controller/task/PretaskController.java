package com.lans.scm.controller.task;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.common.MaterialTypes;
import com.lans.scm.service.*;
import com.lans.scm.util.CommonUtils;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.apache.ibatis.annotations.Param;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/pretask")
public class PretaskController {
    @Autowired
    private PretaskService pretaskService;
    @Autowired
    private GoodsService goodsService;

    @Autowired
    PretaskbomItemService pretaskbomItemService;
    @Autowired
    BomService bomService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    TaskService taskService;
    @Autowired
    GoodsBomReplaceService goodsBomReplaceService;

    @PostMapping("/addPreTask")
    @Transactional(rollbackFor = Exception.class)
    public Result addPreTask(@RequestBody List<Pretask> list_pre_tasks) {
        //1.先查询是否有bom--如果没有bom---就禁止下发生产单
        List<Long> list_goods_ids = list_pre_tasks.stream().map(Pretask::getGoodsId).distinct().toList();

        list_goods_ids.forEach(goodsId -> {
            Long count = bomService.lambdaQuery().eq(Bom::getGoodsId, goodsId).count();
            if (count == 0) {
                Goods goods = goodsService.getById(goodsId);
                throw new RuntimeException(goods.getName() + " :请先添加BOM");
            }

        });

        int enterPriseId = LansTools.getEnterPriseId();
        String hms = DateUtils.get_hms();
        int index = 0;
        for (Pretask pretask : list_pre_tasks) {
            //1.获取商品信息
            Goods goods = goodsService.getById(pretask.getGoodsId());
            pretask.setGoodsName(goods.getName());

            String code = "PT" + hms + (index++);
            pretask.setCode(code);
            pretask.setMaterialTypes(goods.getMaterialTypes());
            pretask.setSn(goods.isSn());
            pretask.setSpec(goods.getSpec());
            pretask.setEnterpriseId(enterPriseId);
            pretaskService.save(pretask);

//            //2.查询所有bomItem
            List<BomItem> list_bomitems = bomService.listNestedProcessItemsByGoodsId(pretask.getGoodsId());
            //1.构建第一个bomItem---构建一个成品出来
            PretaskbomItem pretaskbomItem = new PretaskbomItem();
            pretaskbomItem.setPtId(pretask.getId());
            pretaskbomItem.setMaterialTypes(goods.getMaterialTypes());
            pretaskbomItem.setSn(goods.isSn());
            pretaskbomItem.setGoodsName(goods.getName());
            pretaskbomItem.setGoodsId(goods.getId());
            pretaskbomItem.setSpec(goods.getSpec());
//            pretaskbomItem.setSpuspecs(goods.getSpuSpecs());
            Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
            if (unit != null) {
                pretaskbomItem.setUnit(unit.getName());
            }
            pretaskbomItem.setTaskCount(pretask.getCount());
            pretaskbomItem.setHasNodes(true);
            pretaskbomItem.setLevel(0);
            pretaskbomItemService.save(pretaskbomItem);
            //3.构建pretaskbom
            generatePretaskbomItems(pretask.getId(), pretask.getCount(), pretaskbomItem.getId(), list_bomitems, "", "");

        }
        ;
        return Result.success();
    }


    /**
     * 只能修改最迟完工时间和数量
     */
    @PostMapping("/updatePreTask")
    @Transactional(rollbackFor = Exception.class)
    public Result upatePretask(@RequestBody Pretask pretask) {
        //1.先查找本地pretask---比对是否改变了数量
        Pretask pretask_local = pretaskService.getById(pretask.getId());
        if (pretask_local.getCount().compareTo(pretask.getCount()) != 0) {
            Goods goods = goodsService.getById(pretask.getGoodsId());
            //2.删除pretaskbom;如何重新构建pretaskbom
            boolean remove = pretaskbomItemService.remove(new LambdaQueryWrapper<PretaskbomItem>().eq(PretaskbomItem::getPtId, pretask.getId()));
            //3.重新构建pretaskbom
            List<BomItem> list_bomitems = bomService.listNestedProcessItemsByGoodsId(pretask.getGoodsId());
            //1.构建第一个bomItem---构建一个成品出来
            PretaskbomItem pretaskbomItem = new PretaskbomItem();
            pretaskbomItem.setPtId(pretask.getId());
            pretaskbomItem.setGoodsName(goods.getName());
            pretaskbomItem.setGoodsId(goods.getId());
            pretaskbomItem.setMaterialTypes(goods.getMaterialTypes());
            pretaskbomItem.setSn(goods.isSn());
            pretaskbomItem.setSpec(goods.getSpec());
//            pretaskbomItem.setSpuspecs(goods.getSpuSpecs());
            Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
            if (unit != null) {
                pretaskbomItem.setUnit(unit.getName());
            }
            pretaskbomItem.setTaskCount(pretask.getCount());
            pretaskbomItem.setHasNodes(true);
            pretaskbomItem.setLevel(0);
            pretaskbomItemService.save(pretaskbomItem);
            generatePretaskbomItems(pretask.getId(), pretask.getCount(), null, list_bomitems, "", "");
        }
        pretaskService.updateById(pretask);
        return Result.success();
    }

    @GetMapping("/listPreTask")
    public Result listPreTask(@DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startTime, @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endTime, int currentPage, int pageSize,
                              @RequestParam(required = false) Integer executeState) {
        int enterPriseId = LansTools.getEnterPriseId();

        LambdaQueryWrapper<Pretask> wrapper = new LambdaQueryWrapper<Pretask>()
                .eq(Pretask::getEnterpriseId, enterPriseId)
                .orderByDesc(Pretask::getCreateTime);

        wrapper.between(Pretask::getCreateTime, startTime, endTime);

        //执行进度过滤
        if (executeState != null) {
            wrapper.eq(Pretask::getExecuteState, executeState);
        }

        //不显示已经绑定到组任务中的
        wrapper.isNull(Pretask::getPtmId);
        Page<Pretask> page = pretaskService.page(new Page<>(currentPage, pageSize), wrapper);
        return Result.success(page);
    }

    /**
     * 依据外键---会关联删除--pretaskitem,pretaskbom,task,task_serial_product
     */
    @PostMapping("/deletePreTasks")
    @Transactional(rollbackFor = Exception.class)
    public Result deletePreTasks(@RequestBody List<Long> list_pretask_ids) {
        pretaskService.removeBatchByIds(list_pretask_ids);
        //pretaskBom--也删除
        boolean remove = pretaskbomItemService.lambdaUpdate()
                .in(PretaskbomItem::getPtId, list_pretask_ids)
                .remove();
        return Result.success();
    }

    @PostMapping("/updateUrgentLevel")
    @Transactional(rollbackFor = Exception.class)
    public Result updateUrgentLevel(@RequestParam("urgentLevel") int urgentLevel, @RequestBody List<Long> list_pretask_ids) {
        pretaskService.lambdaUpdate().set(Pretask::getUrgentLevel, urgentLevel).in(Pretask::getId, list_pretask_ids).update();

        taskService.lambdaUpdate().set(Task::getUrgentLevel, urgentLevel).in(Task::getPtId, list_pretask_ids).update();
        return Result.success();
    }


    @Transactional
    public void generatePretaskbomItems(long preTaskId, BigDecimal taskCount, Long pid, List<BomItem> list_items, String upperPath, String upperRatio) {
        list_items.forEach(bomItem -> {
            Goods goods = goodsService.getById(bomItem.getGoodsId());
            PretaskbomItem pretaskbomItem = new PretaskbomItem();
            pretaskbomItem.setPtId(preTaskId);
            pretaskbomItem.setGoodsName(goods.getName());
            pretaskbomItem.setHasReplace(bomItem.isHasReplace());//设置可替换性
            pretaskbomItem.setOriginGoodsId(goods.getId());//设置原始goodsId--防止替换后--找不到原始goodsId
            pretaskbomItem.setGoodsId(goods.getId());
            pretaskbomItem.setSpec(goods.getSpec());
            pretaskbomItem.setMaterialTypes(goods.getMaterialTypes());
            pretaskbomItem.setSn(goods.isSn());
//            pretaskbomItem.setSpuspecs(goods.getSpuSpecs());
            //构建path
            if (StrUtil.isEmptyIfStr(upperPath)) {
                pretaskbomItem.setBomItemIdPath(bomItem.getId() + "");
                pretaskbomItem.setBomItemRatio(bomItem.getCount() + "");
            } else {
                pretaskbomItem.setBomItemIdPath(upperPath + "," + bomItem.getId());
                pretaskbomItem.setBomItemRatio(upperRatio + "," + bomItem.getCount());
            }
            //构建了pid
            pretaskbomItem.setPid(pid);
            Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
            if (unit != null) {
                pretaskbomItem.setUnit(unit.getName());
            }
            BigDecimal bg_total_task_count = taskCount.multiply(bomItem.getCount()).setScale(2, RoundingMode.HALF_UP);
            pretaskbomItem.setTaskCount(bg_total_task_count);
            pretaskbomItem.setHasNodes(bomItem.getList_items() != null && !bomItem.getList_items().isEmpty());
            //设置层级
            int level = pretaskbomItem.getBomItemIdPath().split(",").length;
            pretaskbomItem.setLevel(level);
            pretaskbomItemService.save(pretaskbomItem);
            if (pretaskbomItem.isHasNodes()) {
                generatePretaskbomItems(preTaskId, bg_total_task_count, pretaskbomItem.getId(), bomItem.getList_items(), pretaskbomItem.getBomItemIdPath(), pretaskbomItem.getBomItemRatio());
            }
        });
    }

    @GetMapping("/listByPtmId")
    public Result listByPtmId(long ptmId) {
        List<Pretask> list_pretask = pretaskService.lambdaQuery().eq(Pretask::getPtmId, ptmId).list();
        return Result.success(list_pretask);
    }

    @GetMapping("/listByPtId")
    public Result listByPtId(long ptId) {
        List<Pretask> list = pretaskService.lambdaQuery().eq(Pretask::getId, ptId).list();
        return Result.success(list);
    }

    @GetMapping("/getById")
    public Result getById(long id) {
        Pretask pretask = pretaskService.getById(id);
        return Result.success(pretask);
    }

    @GetMapping("/getBomWithReplaceByPtId")
    public Result getBomWithReplaceByPtId(Long ptId) {
        List<PretaskbomItem> list_all = pretaskbomItemService.lambdaQuery().eq(PretaskbomItem::getPtId, ptId).list();
        //1.拆分替换出来的行----依据replaceGroupId分组---挂到各自的原始行上
        Map<Long, List<PretaskbomItem>> map_parts = list_all.stream()
                .filter(item -> item.getReplaceGroupId() != null && item.getReplaceGroupId() > 0)
                .collect(Collectors.groupingBy(PretaskbomItem::getReplaceGroupId));
        //2.只返回原始行----拆分行不再作为独立节点展示
        List<PretaskbomItem> list = list_all.stream()
                .filter(item -> item.getReplaceGroupId() == null || item.getReplaceGroupId() <= 0)
                .toList();
        list.forEach(item -> {
            List<PretaskbomItem> list_parts = map_parts.getOrDefault(item.getId(), new ArrayList<>());
            //该节点的原始总量 = 原始行数量 + 已拆分行数量
            BigDecimal originTaskCount = item.getTaskCount();
            for (PretaskbomItem part : list_parts) {
                originTaskCount = originTaskCount.add(part.getTaskCount());
            }
            item.setOriginTaskCount(originTaskCount);
            if (item.isHasReplace()) {
                item.setList_replace_items(list_parts);
            }
        });
        //将可替换的列出来
        List<PretaskbomItem> list_can_replace = list.stream().filter(PretaskbomItem::isHasReplace).toList();
        list_can_replace.forEach(item -> {
            if (!StrUtil.isEmptyIfStr(item.getBomItemIdPath())) {
                String[] bomItemIdPath_aar = item.getBomItemIdPath().split(",");
                //获取最后一个
                long bomItemId = Long.parseLong(bomItemIdPath_aar[bomItemIdPath_aar.length - 1]);
                //查找可替换的
                List<GoodsBomReplace> list_replace2 = goodsBomReplaceService.lambdaQuery().eq(GoodsBomReplace::getBomItemId, bomItemId).list();
                ArrayList<Goods> list_replace_goods = new ArrayList<>();

                //当前goodsId不等于原始goodsId--说明已经替换过了--那么需要查找出原始的goodsId--以供再次选择进行替换
                //获取一个需要查询的goodsId
                Integer uniqueGoodsId = item.getGoodsId();
                if (!Objects.equals(item.getGoodsId(), item.getOriginGoodsId())) {
                    uniqueGoodsId = item.getOriginGoodsId();
                }

                Goods goods_curr = goodsService.getById(uniqueGoodsId);
                list_replace_goods.add(goods_curr); //需要虚拟构建--不可用旧的item


                for (GoodsBomReplace replace : list_replace2) {
                    //如果开始没有此goods--然后再查询
                    if (!uniqueGoodsId.equals(replace.getGoods2Id())) {
                        Goods goods = goodsService.getById(replace.getGoods2Id());
                        list_replace_goods.add(goods);
                    }

                }
                ;
                item.setList_replace_goods(list_replace_goods);
            }
        });
        return Result.success(list);
    }

    @PostMapping("/confirmPretaskBom")
    @Transactional(rollbackFor = Exception.class)
    public Result confirmPretaskBom(@RequestBody List<PretaskbomItem> list, @Param("ptId") Long ptId) {
        //1.可替换性由hasReplace决定----生成pretaskbom时就已经固定----这里只处理可替换的原始行
        List<PretaskbomItem> list_replace_row = list.stream().filter(PretaskbomItem::isHasReplace).toList();
        //2.拆分替换出来的行----依据replaceGroupId归到各自的原始行上
        Map<Long, List<PretaskbomItem>> map_parts = list.stream()
                .filter(item -> item.getReplaceGroupId() != null && item.getReplaceGroupId() > 0)
                .collect(Collectors.groupingBy(PretaskbomItem::getReplaceGroupId));

        //3.先做全量校验和物料信息填充----校验不通过时不写库
        Map<Long, List<PretaskbomItem>> map_new_items = new HashMap<>();
        Map<Long, List<PretaskbomItem>> map_db_items = new HashMap<>();
        for (PretaskbomItem replaceRow : list_replace_row) {
            //本次提交的该节点全部分配----第一个是原始行自身,其余是拆分出来的物料
            List<PretaskbomItem> list_new_items = new ArrayList<>();
            list_new_items.add(replaceRow);
            list_new_items.addAll(map_parts.getOrDefault(replaceRow.getId(), new ArrayList<>()));

            //查询库中该节点的现有行(原始行 + 已拆分行)----原始总量以此为准
            List<PretaskbomItem> list_db_items = pretaskbomItemService.lambdaQuery()
                    .eq(PretaskbomItem::getPtId, ptId)
                    .and(wrapper -> wrapper.eq(PretaskbomItem::getId, replaceRow.getId())
                            .or().eq(PretaskbomItem::getReplaceGroupId, replaceRow.getId()))
                    .list();
            BigDecimal originTaskCount = list_db_items.stream().map(PretaskbomItem::getTaskCount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);

            //校验----拆分后的数量合计必须与原始总量一致
            BigDecimal newTaskCount = list_new_items.stream().map(PretaskbomItem::getTaskCount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
            if (newTaskCount.compareTo(originTaskCount) != 0) {
                return Result.error("【" + replaceRow.getGoodsName() + "】替换数量合计必须等于原始数量 " + originTaskCount);
            }
            for (PretaskbomItem new_item : list_new_items) {
                if (new_item.getGoodsId() == null) {
                    return Result.error("【" + replaceRow.getGoodsName() + "】存在未选择物料的数量分配");
                }
                Goods goods = goodsService.getById(new_item.getGoodsId());
                if (goods == null) {
                    return Result.error("替换的物料不存在,请刷新后重试");
                }
                new_item.setGoodsName(goods.getName());
                new_item.setSpec(goods.getSpec());
                new_item.setMaterialTypes(goods.getMaterialTypes());
                new_item.setSn(goods.isSn());
                Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
                if (unit != null) {
                    new_item.setUnit(unit.getName());
                }
            }
            map_new_items.put(replaceRow.getId(), list_new_items);
            map_db_items.put(replaceRow.getId(), list_db_items);
        }
        //4.校验通过----统一落库
        for (PretaskbomItem replaceRow : list_replace_row) {
            List<PretaskbomItem> list_new_items = map_new_items.get(replaceRow.getId());
            List<PretaskbomItem> list_db_items = map_db_items.get(replaceRow.getId());
            //原始行始终保留可替换性----拆分行指向原始行
            replaceRow.setHasReplace(true);
            replaceRow.setReplaceGroupId(null);
            List<PretaskbomItem> list_update = new ArrayList<>();
            list_update.add(replaceRow);
            List<PretaskbomItem> list_insert = new ArrayList<>();
            List<PretaskbomItem> list_used = new ArrayList<>();

            //拆分行与库中现有行按物料配对----配上的更新,配不上的新增
            List<PretaskbomItem> list_db_parts = list_db_items.stream()
                    .filter(item -> !item.getId().equals(replaceRow.getId())).toList();
            for (int i = 1; i < list_new_items.size(); i++) {
                PretaskbomItem new_item = list_new_items.get(i);
                PretaskbomItem db_item = list_db_parts.stream()
                        .filter(item -> Objects.equals(item.getGoodsId(), new_item.getGoodsId()))
                        .findFirst().orElse(null);
                if (db_item != null) {
                    new_item.setId(db_item.getId());
                    new_item.setHasReplace(false);
                    new_item.setReplaceGroupId(replaceRow.getId());
                    list_update.add(new_item);
                    list_used.add(db_item);
                } else {
                    PretaskbomItem insert_item = new PretaskbomItem();
                    insert_item.setPtId(ptId);
                    insert_item.setPtmId(replaceRow.getPtmId());
                    insert_item.setPid(replaceRow.getPid());
                    insert_item.setBomItemIdPath(replaceRow.getBomItemIdPath());
                    insert_item.setBomItemRatio(replaceRow.getBomItemRatio());
                    insert_item.setLevel(replaceRow.getLevel());
                    insert_item.setHasNodes(replaceRow.isHasNodes());
                    insert_item.setOriginGoodsId(replaceRow.getOriginGoodsId());
                    insert_item.setHasReplace(false);
                    insert_item.setReplaceGroupId(replaceRow.getId());
                    insert_item.setGoodsId(new_item.getGoodsId());
                    insert_item.setGoodsName(new_item.getGoodsName());
                    insert_item.setSpec(new_item.getSpec());
                    insert_item.setUnit(new_item.getUnit());
                    insert_item.setMaterialTypes(new_item.getMaterialTypes());
                    insert_item.setSn(new_item.isSn());
                    insert_item.setTaskCount(new_item.getTaskCount());
                    list_insert.add(insert_item);
                }
            }
            //库中已经不再使用的拆分行----删除
            List<Long> list_remove_ids = list_db_parts.stream()
                    .filter(item -> !list_used.contains(item))
                    .map(PretaskbomItem::getId).toList();

            pretaskbomItemService.updateBatchById(list_update);
            if (!list_insert.isEmpty()) {
                pretaskbomItemService.saveBatch(list_insert);
            }
            if (!list_remove_ids.isEmpty()) {
                pretaskbomItemService.removeByIds(list_remove_ids);
            }
        }
        //更新pretask上bom确认的时间
        boolean update = pretaskService.lambdaUpdate().set(Pretask::getBomSureTime, DateUtils.get_hms2())
                .eq(Pretask::getId, ptId).update();
        return Result.success();
    }



    @GetMapping("searchBomByGoodsNameDim")
    public Result searchBomByGoodsNameDim(String goodsName) {
        int enterPriseId = LansTools.getEnterPriseId();
        //不搜索成品即可
        List<Goods> list_goods = goodsService.list(new LambdaQueryWrapper<Goods>()
                .eq(Goods::getEnterpriseId, enterPriseId)
                .eq(Goods::isSpuProduct, false)//把spu过滤掉就可以
                //自加工,委外加工都可以
                .and(wrapper -> wrapper.like(Goods::getMaterialTypes, MaterialTypes.PROCESSSELF)
                        .or().like(Goods::getMaterialTypes, MaterialTypes.PROCESSOUT))
//                .apply("EXISTS  (select 1 from bom where goodsId = goods.id)") //没有bom也允许下单
                .like(Goods::getName, goodsName));

        list_goods.forEach(item -> {
            goodsService.addAttr(item);
        });
        return Result.success(list_goods);
    }
}


























