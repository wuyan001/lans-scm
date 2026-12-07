package com.lans.scm.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.*;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.mapper.PretaskbomItemMapper;
import com.lans.scm.mapper.PretaskitemMapper;
import com.lans.scm.service.*;
import com.lans.scm.mapper.BomMapper;
import com.lans.scm.util.LansTools;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
* @author lsg
* @description 针对表【bom】的数据库操作Service实现
* @createDate 2025-12-16 08:36:54
*/
@Service
public class BomServiceImpl extends ServiceImpl<BomMapper, Bom>
    implements BomService{
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    BomItemService bomItemService;
    @Autowired
     PretaskbomItemService pretaskbomItemService;

    //只获取一层bom
    @Override
    public List<BomItem> listItemsByGoodsId(long goodsId) {

        List<Bom> list = list(new LambdaQueryWrapper<Bom>()
                .eq(Bom::getGoodsId, goodsId)
                .eq(Bom::getEnterpriseId, LansTools.getEnterPriseId()));
        Bom bom = null;
        if (!list.isEmpty()) {
            bom = list.get(0);
        }
        List<BomItem> list_item = new ArrayList<>();
        if (bom != null) {
            list_item = bomItemService.list(new LambdaQueryWrapper<BomItem>()
                    .eq(BomItem::getPid, bom.getId()));

            list_item.forEach(item -> {
                Goods goods = goodsService.getById(item.getGoodsId());
                Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
                if (unit != null) {
                    goods.setUnit_base(unit.getName());
                }
                item.setGoods(goods);
            });

        }
        return list_item;
    }


    //获取嵌套的item---item挂载items
    @Override
    public List<BomItem> listNestedProcessItemsByGoodsId(long goodsId) {
        //1.先找到bom
         List<Bom> list = list(new LambdaQueryWrapper<Bom>().eq(Bom::getGoodsId,goodsId));
         if (!list.isEmpty()){
             Bom bom = list.get(0);
             //2.查找bomitem
             List<BomItem> list_items = bomItemService.list(new LambdaQueryWrapper<BomItem>().eq(BomItem::getPid, bom.getId()));
//             bom.setList_items(list_items);
             //3.判断每一个是否有bom
             list_items.forEach(this::listNestedBomItem);
             return list_items;
         }
        return null;
    }

//    @Override
//    public void buildNestBomItemByPretask(Pretask pretask) {
//        //2.查询所有bomItem
//        List<BomItem> list_bomitems = listNestedProcessItemsByGoodsId(pretask.getGoodsId());
//        Goods goods = goodsService.getById(pretask.getGoodsId());
//        //1.构建第一个bomItem---构建一个成品出来
//        PretaskbomItem pretaskbomItem = new PretaskbomItem();
//        pretaskbomItem.setPtId(pretask.getId());
//        pretaskbomItem.setMaterialTypes(goods.getMaterialTypes());
//        pretaskbomItem.setSn(goods.isSn());
//        pretaskbomItem.setGoodsName(goods.getName());
//        pretaskbomItem.setGoodsId(goods.getId());
//        pretaskbomItem.setSpec(goods.getSpec());
//        pretaskbomItem.setSpuspecs(goods.getSpuSpecs());
//        Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
//        if (unit !=null){
//            pretaskbomItem.setUnit(unit.getName());
//        }
//        pretaskbomItem.setTaskCount(pretask.getCount());
//        pretaskbomItem.setHasNodes(true);
//        pretaskbomItem.setLevel(0);
//        pretaskbomItemService.save(pretaskbomItem);
//        //3.构建pretaskbom
//        generatePretaskbomItems(pretask.getId(),pretask.getCount(),pretaskbomItem.getId(),list_bomitems,"","");
//    }
//    @Transactional
//    public void generatePretaskbomItems(long preTaskId,BigDecimal taskCount,Long pid,  List<BomItem> list_items,String upperPath,String upperRatio){
//        list_items.forEach(bomItem -> {
//            Goods goods = goodsService.getById(bomItem.getGoodsId());
//            PretaskbomItem pretaskbomItem = new PretaskbomItem();
//            pretaskbomItem.setPtId(preTaskId);
//            pretaskbomItem.setGoodsName(goods.getName());
//            pretaskbomItem.setGoodsId(goods.getId());
//            pretaskbomItem.setSpec(goods.getSpec());
//            pretaskbomItem.setMaterialTypes(goods.getMaterialTypes());
//            pretaskbomItem.setSn(goods.isSn());
//            pretaskbomItem.setSpuspecs(goods.getSpuSpecs());
//            //构建path
//            if (StrUtil.isEmptyIfStr(upperPath)){
//                pretaskbomItem.setBomItemIdPath(bomItem.getId()+"");
//                pretaskbomItem.setBomItemRatio(bomItem.getCount()+"");
//            }else{
//                pretaskbomItem.setBomItemIdPath(upperPath+","+bomItem.getId());
//                pretaskbomItem.setBomItemRatio(upperRatio+","+bomItem.getCount());
//            }
//            //构建了pid
//            pretaskbomItem.setPid(pid);
//            Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
//            if (unit !=null){
//                pretaskbomItem.setUnit(unit.getName());
//            }
//            BigDecimal bg_total_task_count = taskCount.multiply(bomItem.getCount()).setScale(2, RoundingMode.HALF_UP);
//            pretaskbomItem.setTaskCount(bg_total_task_count);
//            pretaskbomItem.setHasNodes(bomItem.getList_items() != null && !bomItem.getList_items().isEmpty());
//            //设置层级
//            int level = pretaskbomItem.getBomItemIdPath().split(",").length;
//            pretaskbomItem.setLevel(level);
//            pretaskbomItemService.save(pretaskbomItem);
//            if (pretaskbomItem.isHasNodes()){
//                generatePretaskbomItems(preTaskId,bg_total_task_count,pretaskbomItem.getId(),bomItem.getList_items(),pretaskbomItem.getBomItemIdPath(),pretaskbomItem.getBomItemRatio());
//            }
//        });
//    }

    private void listNestedBomItem(BomItem bomItem){
        //先找他的bom
        List<Bom> list_boms = list(new LambdaQueryWrapper<Bom>().eq(Bom::getGoodsId, bomItem.getGoodsId()));
        if (!list_boms.isEmpty()){
            Bom bom = list_boms.get(0);
            //查找bomitems
            List<BomItem> list_items = bomItemService.list(new LambdaQueryWrapper<BomItem>().eq(BomItem::getPid, bom.getId()));
            if (!list_items.isEmpty()){
                bomItem.setList_items(list_items);
                list_items.forEach(this::listNestedBomItem);

            }
        }

    }
}

























