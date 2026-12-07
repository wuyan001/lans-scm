package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.GoodsSpuOptionValue;
import com.lans.scm.bean.OptionValue;
import com.lans.scm.service.GoodsSpuOptionValueService;
import com.lans.scm.mapper.GoodsSpuOptionValueMapper;
import com.lans.scm.service.OptionValueService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
* @author lsg
* @description 针对表【goods_spu_option_value】的数据库操作Service实现
* @createDate 2025-12-11 10:44:33
*/
@Service
public class GoodsSpuOptionValueServiceImpl extends ServiceImpl<GoodsSpuOptionValueMapper, GoodsSpuOptionValue>
    implements GoodsSpuOptionValueService{
    @Autowired
    OptionValueService optionValueService;

    @Override
    public String getSimpleOptionValue(Long goodsId) {
        List<GoodsSpuOptionValue> list_goods_option_values = lambdaQuery().eq(GoodsSpuOptionValue::getGoodsId, goodsId).list();
        if (!list_goods_option_values.isEmpty()){
            List<Integer> list_goods_optionValueIds = list_goods_option_values.stream().map(GoodsSpuOptionValue::getOptionValueId).toList();
            List<OptionValue> list_option_values = optionValueService.lambdaQuery().in(OptionValue::getId, list_goods_optionValueIds).list();
            String simple_spu_specs = list_option_values.stream().map(OptionValue::getText).collect(Collectors.joining(","));
            return simple_spu_specs;
        }
        return null;
    }
}




