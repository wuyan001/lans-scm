package com.lans.scm.service.impl;

import cn.hutool.core.lang.Pair;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Pretask;
import com.lans.scm.service.PretaskService;
import com.lans.scm.mapper.PretaskMapper;
import io.micrometer.common.util.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
* @author lsg
* @description 针对表【pretask】的数据库操作Service实现
* @createDate 2025-12-25 18:35:03
*/
@Service
public class PretaskServiceImpl extends ServiceImpl<PretaskMapper, Pretask>
    implements PretaskService{

    @Override
    public Pair<String, String> getPairSaleRelaitonIds(List<Pretask> list) {
        // 拼接 orderSaleIds（过滤 null 或空）
        String orderSaleIds = list.stream()
                .filter(item -> !StrUtil.isEmptyIfStr(item.getOrderSaleIds()))
                .flatMap(item -> Arrays.stream(item.getOrderSaleIds().split(",")))
                .map(String::trim)
                .distinct()
                .collect(Collectors.joining(","));

        // 拼接 orderItemSaleIds（过滤 null 或空）
        String orderItemSaleIds = list.stream()
                .filter(item -> !StrUtil.isEmptyIfStr(item.getOrderItemSaleIds()))
                .flatMap(item -> Arrays.stream(item.getOrderItemSaleIds().split(",")))
                .map(String::trim)
                .distinct()
                .collect(Collectors.joining(","));


        return new Pair<>(orderSaleIds, orderItemSaleIds);
    }
}




