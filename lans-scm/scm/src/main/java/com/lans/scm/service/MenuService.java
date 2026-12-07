package com.lans.scm.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.lans.scm.bean.Menu;
import com.baomidou.mybatisplus.extension.service.IService;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
* @author HP
* @description 针对表【menu(菜单)】的数据库操作Service
* @createDate 2024-07-05 16:49:14
*/
public interface MenuService extends IService<Menu> {
    List<Menu> listMenu(@Param(Constants.WRAPPER) Wrapper wrapper);
    IPage<Menu> listPage(IPage<Menu> page, @Param(Constants.WRAPPER) Wrapper<Menu> queryWrapper);

    List<Menu> querAllSubMenus(Integer menuId);
}
