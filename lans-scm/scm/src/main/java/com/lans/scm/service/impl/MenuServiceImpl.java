package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Menu;
import com.lans.scm.service.MenuService;
import com.lans.scm.mapper.MenuMapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author HP
* @description 针对表【menu(菜单)】的数据库操作Service实现
* @createDate 2024-07-05 16:49:14
*/
@Service
public class MenuServiceImpl extends ServiceImpl<MenuMapper, Menu>
    implements MenuService{
    @Autowired
    MenuMapper menuMapper;
    @Override
    public List<Menu> listMenu(Wrapper wrapper) {
        return menuMapper.listMenu(wrapper);
    }

    @Override
    public IPage<Menu> listPage(IPage<Menu> page, Wrapper<Menu> queryWrapper) {
        return menuMapper.listPage(page, queryWrapper);
    }

    @Override
    public List<Menu> querAllSubMenus(Integer menuId) {
        return menuMapper.queryAllSumMenus(menuId);
    }
}




