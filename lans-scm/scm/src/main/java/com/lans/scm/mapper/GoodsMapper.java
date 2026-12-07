package com.lans.scm.mapper;

import com.lans.scm.bean.Goods;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

/**
* @author HP
* @description 针对表【goods】的数据库操作Mapper
* @createDate 2024-02-04 16:12:52
* @Entity com.lans.scm.bean.Goods
*/
public interface GoodsMapper extends BaseMapper<Goods> {
    @Select("select * from goods where id = #{id}")
    public  Goods getById(Long id);
}




