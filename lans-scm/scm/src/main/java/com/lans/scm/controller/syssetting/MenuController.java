package com.lans.scm.controller.syssetting;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.Menu;
import com.lans.scm.bean.MenuRole;
import com.lans.scm.json.MenuRolePerm;
import com.lans.scm.service.MenuRoleService;
import com.lans.scm.service.MenuService;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("menu")
public class MenuController {

    @Autowired
    MenuService menuService;
    @Autowired
    MenuRoleService menuRoleService;

    @GetMapping("/page")
    public Result page(
            @RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
            @RequestParam(name = "menuId") Integer menuId,
            @RequestParam(name = "title") String title,
            @RequestParam(name = "filename") String filename,
            @RequestParam(name = "componentName") String componentName,
            @RequestParam(name = "path") String path,
            @RequestParam(name = "pageSize", defaultValue = "50") Long pageSize) {

        QueryWrapper<Menu> wrapper = new QueryWrapper<>();
        if (menuId != null && menuId > 0) {
            //将他和他下方的都筛选出来
            List<Menu> list_subMenus = menuService.querAllSubMenus(menuId);
            if (!list_subMenus.isEmpty()) {
                String list_sub_menuIds = list_subMenus.stream().map(menu -> menu.getId() + "").collect(Collectors.joining(","));
                wrapper.inSql("id", list_sub_menuIds);
            }
        }
        if (!StrUtil.isEmptyIfStr(title)){
            wrapper.like("title", title);
        }
        if (!StrUtil.isEmptyIfStr(path)){
            wrapper.like("path", path);
        }
        //文件名
        if (!StrUtil.isEmptyIfStr(filename)){
            wrapper.like("component", filename);
        }
        //组件名
        if (!StrUtil.isEmptyIfStr(componentName)){
            wrapper.like("name", componentName);
        }
        IPage<Menu> page = menuService.listPage(new Page<>(currentPage, pageSize), wrapper);
        return Result.success(page);
    }

    @GetMapping("/getMenuList")
    public Result getMenuList(String types) {
        QueryWrapper<Menu> queryWrapper = new QueryWrapper<>();
        if (types != null) {
            queryWrapper.in("type", types.split(","));
        }
        List<Menu> list = menuService.list(queryWrapper);

        Menu root = new Menu();
        root.setId(0L);
        root.setTitle("顶级菜单");
        root.setIcon("ic:outline-home");
        list.add(0, root);

        return Result.success(list);
    }

    @PostMapping("/saveOrUpdate")
    public Result saveOrUpdate(@RequestBody Menu menu) {
        return Result.success(menuService.saveOrUpdate(menu));
    }


    @PostMapping("/delById")
    @Transactional
    public Result delById(@RequestBody Menu menu) {
        //1.删除菜单-角色
        boolean remove = menuRoleService.remove(new QueryWrapper<MenuRole>().eq("menu_id", menu.getId()));
        //2.删除菜单
        boolean b = menuService.removeById(menu.getId());
        return Result.success();
    }

    @PostMapping("/removeBatchByIds")
    public Result removeBatchByIds(@RequestBody List<Long> ids) {
        return Result.success(menuService.removeBatchByIds(ids));
    }

    @PostMapping("/saveMenuRole")
    public Result saveMenuRole(@RequestBody MenuRolePerm menuRolePerm) {
        if (ObjUtil.isNotNull(menuRolePerm) && menuRolePerm.getId() != null) {
            menuRoleService.remove(new QueryWrapper<MenuRole>().eq("menu_id", menuRolePerm.getId()));

            if (ObjUtil.isNotNull(menuRolePerm) && CollUtil.isNotEmpty(menuRolePerm.getRoles())) {
                List<MenuRole> menuRoles = new ArrayList<>();
                for (Integer roleId : menuRolePerm.getRoles()) {
                    MenuRole menuRole = new MenuRole();
                    menuRole.setMenuId(menuRolePerm.getId());
                    menuRole.setRoleId(roleId);
                    menuRoles.add(menuRole);
                }
                menuRoleService.saveBatch(menuRoles);
            }

        }
        return Result.success();
    }
}
