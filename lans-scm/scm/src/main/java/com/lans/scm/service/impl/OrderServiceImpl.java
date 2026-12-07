package com.lans.scm.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Order;
import com.lans.scm.bean.OrderItem;
import com.lans.scm.bean.OrderItemDzs;
import com.lans.scm.common.DzState;
import com.lans.scm.common.OrderItemState;
import com.lans.scm.common.OrderState;
import com.lans.scm.common.OrderType;
import com.lans.scm.mapper.OrderItemDzsMapper;
import com.lans.scm.mapper.OrderItemMapper;
import com.lans.scm.service.OrderItemDzsService;
import com.lans.scm.service.OrderItemService;
import com.lans.scm.service.OrderService;
import com.lans.scm.mapper.OrderMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
* @author HP
* @description 针对表【order】的数据库操作Service实现
* @createDate 2024-03-05 20:45:12
*/
@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order>
    implements OrderService{
    @Autowired
    OrderItemDzsMapper orderItemDzsMapper;


    @Override
    public int getDzState(Order order) {
        List<OrderItemDzs> list_dz_items =    orderItemDzsMapper.listByOrderId(order.getId());
        if (!StrUtil.isEmptyIfStr(order.getDzTime())){ //对账结束
            return DzState.DZEND;
        }else  if (StrUtil.isEmptyIfStr(order.getDzTime()) && list_dz_items.isEmpty()){// 未对账
            return  DzState.DZUN;
        }else if (StrUtil.isEmptyIfStr(order.getDzTime()) && !list_dz_items.isEmpty()){//对账中--有差异
            //有差异--只要两者报价不一致就是有差异
            if (isCy(list_dz_items)){
                return DzState.DZCY; //有差异
            }else{
                return  DzState.DZING;//对账中
            }
        }
        return 0;
    }

    private boolean isCy(List<OrderItemDzs> list_dz_items) {
        //只要有一个价格不一致，就是有差异
        Map<Long, List<OrderItemDzs>> map_itemId_list = list_dz_items.stream().collect(Collectors.groupingBy(OrderItemDzs::getYsItemId));
        for (List<OrderItemDzs> list_dz_items_itemId : map_itemId_list.values()) {
            //判断当中价格是否有不一致的
            long dz_price_count = list_dz_items_itemId.stream().map(item -> Float.parseFloat(item.getDzPrice())).distinct().count();
            if (dz_price_count>1){
                return  true;
            }
        }

        return  false;

    }
}




