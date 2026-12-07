package com.lans.scm.controller.mdview;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lans.scm.bean.Goods;
import com.lans.scm.bean.GoodsDaycare;
import com.lans.scm.bean.Unit;
import com.lans.scm.bean.User;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.service.GoodsDaycareService;
import com.lans.scm.service.GoodsService;
import com.lans.scm.service.GoodsUnitService;
import com.lans.scm.service.UnitService;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.apache.ibatis.annotations.Param;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("mdview/goodsdaycare")
public class MdGoodsDaycareController {
    @Autowired
    GoodsDaycareService goodsDaycareService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;

    @RequestMapping("/listByMd")
    public Result listByMd() {
        //先将所有货品拉取下来---然后从自己门店清单中排除false的货品
        User user = LansTools.getUser();

        List<Goods> list_all_goods_yes = goodsService.list(new LambdaQueryWrapper<Goods>().eq(Goods::isDaycare, true).eq(Goods::getEnterpriseId, user.getEnterpriseId()));


        //门店中的是----门店的是----和总部清单不一样的----还有新增的
        List<GoodsDaycare> list_md_tags = goodsDaycareService.list(new LambdaQueryWrapper<GoodsDaycare>().eq(GoodsDaycare::getDeptId, user.getMdId()));

        //将新增的获取出来
        List<GoodsDaycare> list_add_yes = list_md_tags.stream().filter(GoodsDaycare::isDaycare).toList();
        //和系统不一样的
        List<GoodsDaycare> list_sys_deff = list_md_tags.stream().filter(item -> !item.isDaycare()).toList();
        List<Integer> list_goodsId_deff = list_sys_deff.stream().map(GoodsDaycare::getGoodsId).toList();
        list_all_goods_yes.forEach(goods -> {
            if (list_goodsId_deff.contains(goods.getId())){
                goods.setDaycare(!goods.isDaycare());
            }
        });
        list_add_yes.forEach(item ->{
            Goods goods = goodsService.getById(item.getGoodsId());
            goods.setDaycare(true);
            goods.setDaycareCus(true);
            list_all_goods_yes.add(goods);
        });


        list_all_goods_yes.forEach(goods ->{
            //设置单位
//            Unit unit_weight = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.WEIGHT.getType());
//            goods.setUnit_weight(unit_weight.getName());

            Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
            goods.setUnit_base(unit_base.getName());
        });

        return Result.success(list_all_goods_yes);
    }

    @PostMapping("/changeDayCare")
    @Transactional
    public Result changeDayCare(@RequestParam("isDaycare")boolean isDaycare,@RequestBody Goods goods) {
        //1.先查有没有
        GoodsDaycare  md_daycare = goodsDaycareService.getOneOpt(new LambdaQueryWrapper<GoodsDaycare>().eq(GoodsDaycare::getGoodsId, goods.getId()).eq(GoodsDaycare::getDeptId, LansTools.getUser().getMdId())).orElse(null);
        Goods goods_sys = goodsService.getById(goods.getId());
        if (goods_sys.isDaycare() == isDaycare){//两者相等---如果门店还有,那么就将他删除--使用使用系统的
            if (md_daycare != null){ //如果两者相等,门店为null---那么就正常了--应当使用系统的
               goodsDaycareService.remove(new LambdaQueryWrapper<GoodsDaycare>().eq(GoodsDaycare::getGoodsId, goods.getId()).eq(GoodsDaycare::getDeptId, LansTools.getUser().getMdId()));
            }
        }else{ //两者不相等
            //2.如果没有就新增,如果有就更新
            if (md_daycare == null) {
                md_daycare = new GoodsDaycare();
                md_daycare.setGoodsId(goods.getId());
                md_daycare.setDeptId(LansTools.getUser().getMdId());
                md_daycare.setDaycare(isDaycare);
                goodsDaycareService.save(md_daycare);
            } else { //已经有存起来的了----如果和goods本身属性一致,就删除这里的,如果不一致,就更新
                boolean update = goodsDaycareService.update(new LambdaUpdateWrapper<GoodsDaycare>()
                        .eq(GoodsDaycare::getGoodsId, goods.getId())
                        .eq(GoodsDaycare::getDeptId, LansTools.getUser().getMdId())
                        .set(GoodsDaycare::isDaycare, isDaycare));
            }
        }
        return Result.success();
    }

    @GetMapping("/bindGoods")
    public Result bindGoods(Integer goodsId) {
        //先查找一下有没有吧---防止出现两条
        GoodsDaycare  md_daycare = goodsDaycareService.getOneOpt(new LambdaQueryWrapper<GoodsDaycare>().eq(GoodsDaycare::getGoodsId, goodsId).eq(GoodsDaycare::getDeptId, LansTools.getUser().getMdId())).orElse(null);
        if (md_daycare == null){
            GoodsDaycare bean = new GoodsDaycare();
            bean.setGoodsId(goodsId);
            bean.setDeptId(LansTools.getUser().getMdId());
            bean.setDaycare(true);
            goodsDaycareService.save(bean);
        }

        return Result.success();
    }
}
