package com.lans.scm.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.lans.scm.bean.Menu;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author HP
* @description 针对表【menu(菜单)】的数据库操作Mapper
* @createDate 2024-07-05 16:49:14
* @Entity com.lans.scm.bean.Menu
*/
public interface MenuMapper extends BaseMapper<Menu> {
       List<Menu> listMenu(@Param(Constants.WRAPPER) Wrapper wrapper);

    Menu selectByParentId(@Param("pid") Integer parentId);

    IPage<Menu> listPage(IPage<Menu> page, @Param(Constants.WRAPPER) Wrapper<Menu> queryWrapper);


    @Select("with recursive  result as ( select * from menu where id = #{menuId} " +
            "union all  select m2.* from menu m2 ,result m where m2.parent_id = m.id)" +
            " select * from result")
    List<Menu> queryAllSumMenus(@Param("menuId") Integer menuId);
}




