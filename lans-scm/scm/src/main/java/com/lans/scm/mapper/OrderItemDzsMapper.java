package com.lans.scm.mapper;

import com.lans.scm.bean.OrderItemDzs;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;

/**
* @author HP
* @description 针对表【order_item_dzs】的数据库操作Mapper
* @createDate 2024-05-29 09:43:10
* @Entity com.lans.scm.bean.OrderItemDzs
*/
public interface OrderItemDzsMapper extends BaseMapper<OrderItemDzs> {

    List<OrderItemDzs> listByOrderId(Long orderId);
}




