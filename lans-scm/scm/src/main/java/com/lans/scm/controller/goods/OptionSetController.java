package com.lans.scm.controller.goods;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.Goodstype;
import com.lans.scm.bean.OptionSet;
import com.lans.scm.bean.OptionValue;
import com.lans.scm.service.GoodstypeService;
import com.lans.scm.service.OptionSetService;
import com.lans.scm.service.OptionValueService;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/optionSet")
public class OptionSetController {
    @Autowired
    private OptionSetService optionSetService;
    @Autowired
    private OptionValueService optionValueService;
    @Autowired
    private GoodstypeService goodstypeService;

    @GetMapping("/list")
    public Result list(){
        List<OptionSet> list = optionSetService.list(new LambdaQueryWrapper<OptionSet>().eq(OptionSet::getEnterpriseId, LansTools.getEnterPriseId()));
        list.forEach(item ->{
            List<OptionValue> list1 = optionValueService.list(new LambdaQueryWrapper<OptionValue>().eq(OptionValue::getPid, item.getId()));
            item.setValues(list1);

            if (!StrUtil.isEmptyIfStr(item.getGoodsTypeIds())){
                List<Long> list_goodsType_ids = Arrays.stream(item.getGoodsTypeIds().split(",")).map(Long::parseLong).toList();
                item.setList_goodsTypeIds(list_goodsType_ids);
                //还需要获取名称
                List<Goodstype> list_goodsType = goodstypeService.lambdaQuery().in(Goodstype::getId, list_goodsType_ids).list();
                String goodsTypeNames = list_goodsType.stream().map(Goodstype::getName).collect(Collectors.joining(","));
                item.setGoodsTypeNames(goodsTypeNames);
            }
            //需要获取类别
//            Goodstype goodsType = goodstypeService.getById(item.getGoodsTypeId());
//            if (goodsType != null){
//                item.setGoodsTypeName(goodsType.getName());
//            }
        });
        return Result.success(list);

    }

    @GetMapping("/listByGoodsTypeId")
    public Result listByGoodsTypeId(int goodsTypeId){
//        List<OptionSet> list_goodsType_options = optionSetService.lambdaQuery().eq(OptionSet::getGoodsTypeId, goodsTypeId).list();
        List<OptionSet> list_goodsType_options = optionSetService.lambdaQuery().apply("find_in_set({0},goodsTypeIds) > 0", goodsTypeId).list();
        list_goodsType_options.forEach(item ->{
            List<OptionValue> list1 = optionValueService.list(new LambdaQueryWrapper<OptionValue>().eq(OptionValue::getPid, item.getId()));
            item.setValues(list1);
        });
        return Result.success(list_goodsType_options);
    }

    @GetMapping("/deleteOptionSet")
    public Result deleteOptionSet(int id){

        boolean b = optionSetService.removeById(id);
        return Result.success(b);
    }

    @GetMapping("/bindGoodsType")
//    public Result bindGoodsType(long setId, long goodsTypeId){
    public Result bindGoodsType(long setId, String goodsTypeIds){
        boolean update = optionSetService.lambdaUpdate().set(OptionSet::getGoodsTypeIds, goodsTypeIds)
                .eq(OptionSet::getId, setId).update();
        return Result.success();
    }
    @PostMapping("/saveOrUpdateOptionSet")
    public Result saveOrUpdateOptionSet(@RequestBody OptionSet optionSet){
        optionSet.setEnterpriseId(LansTools.getEnterPriseId());
        boolean b = optionSetService.saveOrUpdate(optionSet);
        return  Result.success(optionSet.getId());
    }

    @PostMapping("/saveOrUpdateOptionValue")
    public Result saveOrUpdateOptionValue(@RequestBody OptionValue optionValue){
        //pid需要配置完
        optionValue.setEnterpriseId(LansTools.getEnterPriseId());
        boolean b = optionValueService.saveOrUpdate(optionValue);
        return  Result.success(optionValue.getId());
    }

    @GetMapping("/deleteOptionValue")
    public Result deleteOptionValue(int id){
        boolean b = optionValueService.removeById(id);
        return Result.success(b);

    }
}























