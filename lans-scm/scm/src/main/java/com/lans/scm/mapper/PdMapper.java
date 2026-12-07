package com.lans.scm.mapper;

import com.lans.scm.bean.Pd;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

/**
* @author HP
* @description 针对表【pd】的数据库操作Mapper
* @createDate 2024-06-19 18:04:52
* @Entity com.lans.scm.bean.Pd
*/
public interface PdMapper extends BaseMapper<Pd> {

    @Select("select * from pd where id = #{id}")
    public Pd getPdById(Long id);
}




