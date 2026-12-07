package com.lans.scm.mapper;

import com.lans.scm.bean.OrderItemSale;
import com.lans.scm.bean.OrdersSale;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author lsg
* @description 针对表【orders_sale】的数据库操作Mapper
* @createDate 2026-01-15 18:04:15
* @Entity com.lans.scm.bean.OrdersSale
*/
public interface OrdersSaleMapper extends BaseMapper<OrdersSale> {

    @Select("select * from orders_sale where id in (${ids})")
    public List<OrdersSale> listByIds(@Param("ids") String ids);
}




