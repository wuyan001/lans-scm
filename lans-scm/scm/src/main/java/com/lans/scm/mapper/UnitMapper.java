package com.lans.scm.mapper;
import org.apache.ibatis.annotations.Param;

import com.lans.scm.bean.Unit;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
* @author HP
* @description 针对表【unit】的数据库操作Mapper
* @createDate 2024-02-02 11:51:45
* @Entity com.lans.scm.bean.Unit
*/
public interface UnitMapper extends BaseMapper<Unit> {
    int findIdByName(@Param("name") String name);
}




