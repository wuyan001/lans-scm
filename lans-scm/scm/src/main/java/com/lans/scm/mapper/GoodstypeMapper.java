package com.lans.scm.mapper;
import java.util.List;

import com.lans.scm.bean.Goods;
import org.apache.ibatis.annotations.Param;

import com.lans.scm.bean.Goodstype;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

/**
* @author HP
* @description 针对表【goodstype】的数据库操作Mapper
* @createDate 2024-02-03 17:09:36
* @Entity com.lans.scm.bean.Goodstype
*/
public interface GoodstypeMapper extends BaseMapper<Goodstype> {

    @Select("select id  from goodsType where parentId = #{parentId}")
    List<Integer> getIdsByParentId(@Param("parentId") int parentId);




}




