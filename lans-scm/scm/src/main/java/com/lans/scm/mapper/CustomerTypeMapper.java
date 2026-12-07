package com.lans.scm.mapper;

import com.lans.scm.bean.CustomerType;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author lsg
* @description 针对表【customer_type】的数据库操作Mapper
* @createDate 2026-01-22 08:26:56
* @Entity com.lans.scm.bean.CustomerType
*/
public interface CustomerTypeMapper extends BaseMapper<CustomerType> {

    @Select("select id  from customer_type where parentId = #{parentId}")
    List<Integer> getIdsByParentId(@Param("parentId") int parentId);
}




