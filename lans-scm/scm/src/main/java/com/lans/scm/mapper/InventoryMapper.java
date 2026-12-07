package com.lans.scm.mapper;

import com.lans.scm.bean.Inventory;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author HP
* @description 针对表【inventory】的数据库操作Mapper
* @createDate 2024-04-08 09:34:22
* @Entity com.lans.scm.bean.Inventory
*/
public interface InventoryMapper extends BaseMapper<Inventory> {


    @Select("select * from inventory where deptId = #{dept}")
    List<Inventory> getByDeptId(long dept);

    @Select("select * from inventory where id = #{id}")
    Inventory getById(long id);

    @Select("select * from inventory where id in (#{listPszxInventoryIds})")
    List<Inventory> getByIds(List<Integer> listPszxInventoryIds);
}




