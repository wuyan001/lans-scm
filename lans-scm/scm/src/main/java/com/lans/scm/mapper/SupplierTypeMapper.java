package com.lans.scm.mapper;

import com.lans.scm.bean.SupplierTypes;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author HP
* @description 针对表【supplier_type】的数据库操作Mapper
* @createDate 2025-01-17 17:36:24
* @Entity com.lans.scm.bean.SupplierType
*/
public interface SupplierTypeMapper extends BaseMapper<SupplierTypes> {

    @Select("select id  from supplier_type where parentId = #{parentId}")
    List<Integer> getIdsByParentId(@Param("parentId") int parentId);

}




