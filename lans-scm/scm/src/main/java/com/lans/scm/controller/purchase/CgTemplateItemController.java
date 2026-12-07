package com.lans.scm.controller.purchase;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("cgTemplateDetail")
public class CgTemplateItemController {
    @Autowired
    CgTemplateItemService cgTemplateItemService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    CgTemplateService cgTemplateService;
    @Autowired
    DeptService deptService;
    @Autowired
    UserService userService;
    @Autowired
    private GoodstypeService goodstypeService;


    @GetMapping("/getByTemplateId")
    public Result getByTemplateId(int templateId) {
        List<CgTemplateItem> list_items = cgTemplateItemService.list(new QueryWrapper<CgTemplateItem>().eq("templateId", templateId));
        for (CgTemplateItem item : list_items) {
            Goods goods = goodsService.getById(item.getGoodsId());
            if (goods ==null){
                continue;
            }

            item.setGoodsName(goods.getName());
            item.setGoodsSpec(goods.getSpec());
            Unit unit = goodsUnitService.findUnitByType(item.getGoodsId(), GoodsUnitType.BASE.getType());
            item.setGoodsUnit(unit.getName());
            if (item.getCgId() != null){
                User user = userService.getById(item.getCgId());
                item.setCgName(user.getNickname());
            }

            Goodstype goodstype = goodstypeService.getById(goods.getGoodsTypeId());
            if (goodstype != null){
                item.setGoodsTypeName(goodstype.getName());
            }
        }
        return Result.success(list_items);
    }
    @GetMapping("/getByTemplateIds")
    public Result getByTemplateIds(String templateIds) {
        if (StrUtil.isEmptyIfStr(templateIds)){
            return Result.error("请选择");
        }
        List<CgTemplateItem> list_result = new ArrayList<>();
        String[] template_ids = templateIds.split(",");
        for (String templateId : template_ids) {
            CgTemplate template = cgTemplateService.getById(templateId);
            List<CgTemplateItem> list_items = cgTemplateItemService.lambdaQuery().eq(CgTemplateItem::getTemplateId, templateId).list();
            for (CgTemplateItem item : list_items) {
                Goods goods = goodsService.getById(item.getGoodsId());
                if (goods ==null){
                    continue;
                }

                item.setGoodsName(goods.getName());
                item.setGoodsSpec(goods.getSpec());
                Unit unit = goodsUnitService.findUnitByType(item.getGoodsId(), GoodsUnitType.BASE.getType());
                item.setGoodsUnit(unit.getName());
                if (item.getCgId() != null){
                    User user = userService.getById(item.getCgId());
                    item.setCgName(user.getNickname());
                }

                Goodstype goodstype = goodstypeService.getById(goods.getGoodsTypeId());
                if (goodstype != null){
                    item.setGoodsTypeId(goodstype.getId());
                    item.setGoodsTypeName(goodstype.getName());
                }

                item.setTemplateName(template.getName());
                list_result.add(item);
            }
        }
//        List<CgTemplateItem> list_items = cgTemplateItemService.list(new QueryWrapper<CgTemplateItem>().inSql("templateId", templateIds));

        return Result.success(list_result);
    }
    @GetMapping("/getByCgId")
    public Result getByCgId(int cgId) {
        List<CgTemplateItem> list_items = cgTemplateItemService.list(new QueryWrapper<CgTemplateItem>().eq("cgId", cgId));
        for (CgTemplateItem item : list_items) {
            Goods goods = goodsService.getById(item.getGoodsId());
            if (goods == null){
                continue;
            }
            item.setGoodsName(goods.getName());
            item.setGoodsSpec(goods.getSpec());
            Unit unit = goodsUnitService.findUnitByType(item.getGoodsId(), GoodsUnitType.BASE.getType());
            item.setGoodsUnit(unit.getName());
        }

        return Result.success(list_items);
    }


    /**
     * 一个采购员只能有一个供货清单
     * 通过模板进入详单--然后增加详单
     * 通过采购员进入详单--然后增加详单
     */
    @GetMapping("/addItem_pszx")
    @Transactional
    public Result addItem_pszx(int templateId, int cgId, int goodsId) {
        //1.将当前商品中--其他采购或者模板已经绑定的此商品--进行删除---不管哪个模板,只能有一个--只限定与配送中心
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);
        cgTemplateItemService.remove(new QueryWrapper<CgTemplateItem>()
                .eq("goodsId", goodsId)
                .eq("deptId", dept_pszx.getId()));

        CgTemplate template = null;
        //2.如果是通过模板进行增加
        if (templateId > 0) {
            template = cgTemplateService.getById(templateId);
        } else if (cgId > 0) {//创建采购员时候,就创建模板了
            //a.通过采购查找模板--一个采购,只能有一个采购清单
            template = cgTemplateService.getOne(new QueryWrapper<CgTemplate>().eq("cgId", cgId));
        }
        CgTemplateItem item = new CgTemplateItem();
        item.setTemplateId(template.getId());
        item.setCgId(template.getCgId());
        item.setDeptId(template.getDeptId());
        item.setGoodsId(goodsId);

        cgTemplateItemService.save(item);
        Goods goods = goodsService.getById(item.getGoodsId());
        item.setGoodsName(goods.getName());
        item.setGoodsSpec(goods.getSpec());
        Unit unit = goodsUnitService.findUnitByType(item.getGoodsId(), GoodsUnitType.BASE.getType());
        item.setGoodsUnit(unit.getName());

        Goodstype goodstype = goodstypeService.getById(goods.getGoodsTypeId());
        if (goodstype != null){
            item.setGoodsTypeName(goodstype.getName());
        }
        return Result.success(item);
    }

    @GetMapping("/addItems_pszx")
    @Transactional
    public Result addItems_pszx(int templateId, int cgId, int goodsTypeId) {
        //1.查找配送中心机构
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);
        CgTemplate template = null;
        //2.查找对应的模板
        if (templateId > 0) {
            template = cgTemplateService.getById(templateId);
        } else if (cgId > 0) {//创建采购员时候,就创建模板了
            //a.通过采购查找模板--一个采购,只能有一个采购清单
            template = cgTemplateService.getOne(new QueryWrapper<CgTemplate>().eq("cgId", cgId));
        }
        //3.将当前模板下的商品选出来
        List<CgTemplateItem> list_template_goods = cgTemplateItemService.list(new QueryWrapper<CgTemplateItem>().eq("templateId", template.getId()));

        List<Integer> list_template_goodsIds = list_template_goods.stream().map(CgTemplateItem::getGoodsId).toList();


        //3.将当前类别下的所有商品都选出来
        List<Goods> list_goods_type = goodsService.list(new QueryWrapper<Goods>().eq("goodsTypeId", goodsTypeId));

        for (Goods goods : list_goods_type) {
            //a.将其他模板原有的关系都删除---保证不会出现重复商品---当前模板中的商品不要删除-------出现重复商品会怎样呢?????
            cgTemplateItemService.remove(new QueryWrapper<CgTemplateItem>()
                    .eq("goodsId", goods.getId())
                    .ne("templateId", template.getId())//当前模板中的商品不要删除
                    .eq("deptId", dept_pszx.getId()));

            //b.判断当前模板中是否有当前商品
            if (!list_template_goodsIds.contains(goods.getId())) {
                //b.如果当前模板下没有此商品-----新增模板详单
                CgTemplateItem item = new CgTemplateItem();
                item.setTemplateId(template.getId());
                item.setCgId(template.getCgId());
                item.setDeptId(template.getDeptId());
                item.setGoodsId(goods.getId());
                cgTemplateItemService.save(item);
            }


        }
        return Result.success();
    }

    @GetMapping("/delById_pszx")
    public Result delById_pszx(int itemId) {
        //删除配送中心的详单
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);
        //1.找到所有配送中心的
        boolean b = cgTemplateItemService.removeById(itemId);
        return Result.success();
    }
}
