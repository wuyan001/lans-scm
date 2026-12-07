package com.lans.scm.mapper;

import com.lans.scm.bean.OrderItem;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author HP
* @description 针对表【order_item】的数据库操作Mapper
* @createDate 2024-03-05 19:55:38
* @Entity com.lans.scm.bean.OrderItem
*/
public interface OrderItemMapper extends BaseMapper<OrderItem> {

    @Select("select * from  order_item where orderId = #{orderId}")
     List<OrderItem> listItemByOrderId(long orderId);

    @Delete("delete from  order_item where orderId = #{orderId}")
    int deleteByOrderId_real(long orderId);

    @Delete("delete from  order_item where orderId in (${orderIds})")
    int deleteByOrderIds_real(String orderIds);
}




