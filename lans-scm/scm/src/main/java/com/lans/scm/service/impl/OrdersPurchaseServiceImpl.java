package com.lans.scm.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.*;
import com.lans.scm.mapper.OrdersSaleMapper;
import com.lans.scm.mapper.PretaskMapper;
import com.lans.scm.service.OrdersPurchaseService;
import com.lans.scm.mapper.OrdersPurchaseMapper;
import com.lans.scm.service.OrdersSaleService;
import com.lans.scm.service.PretaskService;
import com.lans.scm.service.PretaskmainService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
* @author lsg
* @description 针对表【orders_purchase】的数据库操作Service实现
* @createDate 2026-01-12 18:16:46
*/
@Service
public class OrdersPurchaseServiceImpl extends ServiceImpl<OrdersPurchaseMapper, OrdersPurchase>
    implements OrdersPurchaseService{

    @Autowired
    OrdersSaleMapper ordersSaleMapper;
    @Autowired
    PretaskMapper pretaskMapper;


    @Override
    public String getFromOrderCodes(OrdersPurchase order) {
        //对应 OrderSateUtils中的getOrderPurchaseFromType方法
        if (!StrUtil.isEmptyIfStr(order.getOrderSaleIds()) &&(!StrUtil.isEmptyIfStr(order.getPtmIds())
                || !StrUtil.isEmptyIfStr(order.getPtIds())) ){ //来源于销售, 生产
            ArrayList<String> list_result = new ArrayList<>();
            if (!StrUtil.isEmptyIfStr(order.getOrderSaleIds())){
                //直接查询即可
//                List<OrdersSale> list_relation_order_sale = ordersSaleService.lambdaQuery().inSql(OrdersSale::getId, order.getOrderSaleIds()).list();
                List<OrdersSale> list_relation_order_sale = ordersSaleMapper.listByIds(order.getOrderSaleIds());
                List<String> list_orderSale_codes = list_relation_order_sale.stream().map(OrdersSale::getCode).toList();
                list_result.addAll(list_orderSale_codes);
            }
            if (!StrUtil.isEmptyIfStr(order.getPtmIds())){
//                List<String> list_pretask_codes = pretaskService.lambdaQuery().inSql(Pretask::getPtmId, order.getPtmIds()).list().stream().map(Pretask::getCode).toList();
                List<String> list_pretask_codes  =   pretaskMapper.listByPtmIds(order.getPtmIds()).stream().map(Pretask::getCode).toList();

                list_result.addAll(list_pretask_codes);
            }else if (!StrUtil.isEmptyIfStr(order.getPtIds())){
//                List<String> list_pretask_codes = pretaskService.lambdaQuery().inSql(Pretask::getId, order.getPtIds()).list().stream().map(Pretask::getCode).toList();
                List<String> list_pretask_codes  =   pretaskMapper.listByIds(order.getPtIds()).stream().map(Pretask::getCode).toList();
                list_result.addAll(list_pretask_codes);
            }
            return  String.join(",", list_result);
        }else if (!StrUtil.isEmptyIfStr(order.getOrderSaleIds())){
            //直接查询即可
//            List<OrdersSale> list_relation_order_sale = ordersSaleService.lambdaQuery().inSql(OrdersSale::getId, order.getOrderSaleIds()).list();
            List<OrdersSale> list_relation_order_sale = ordersSaleMapper.listByIds(order.getOrderSaleIds());
            String from_codes = list_relation_order_sale.stream().map(OrdersSale::getCode).collect(Collectors.joining(","));
            return from_codes;
        }else if (!StrUtil.isEmptyIfStr(order.getPtmIds()) || !StrUtil.isEmptyIfStr(order.getPtIds())){//来源于生产---就包含了手工创建
            if (!StrUtil.isEmptyIfStr(order.getPtmIds())){
//                List<String> list_pretask_codes = pretaskService.lambdaQuery().inSql(Pretask::getPtmId, order.getPtmIds()).list().stream().map(Pretask::getCode).toList();
                List<String> list_pretask_codes  =   pretaskMapper.listByPtmIds(order.getPtmIds()).stream().map(Pretask::getCode).toList();

                 return  String.join(",", list_pretask_codes);
            }else if (!StrUtil.isEmptyIfStr(order.getPtIds())){
//                List<String> list_pretask_codes = pretaskService.lambdaQuery().inSql(Pretask::getId, order.getPtIds()).list().stream().map(Pretask::getCode).toList();
                List<String> list_pretask_codes  =   pretaskMapper.listByIds(order.getPtIds()).stream().map(Pretask::getCode).toList();
                return  String.join(",", list_pretask_codes);
            }
        }

        return ""; //这里可能是手工创建的销售订单
    }


}




























