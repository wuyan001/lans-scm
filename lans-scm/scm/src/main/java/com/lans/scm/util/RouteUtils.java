package com.lans.scm.util;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.json.Route;
import com.lans.scm.service.MenuRoleService;
import com.lans.scm.service.MenuService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class RouteUtils {
    @Autowired
    MenuService menuService;
    @Autowired
    MenuRoleService menuRoleService;

    public List<Route> buildRouteTree() {
        //依据角色获取对应的菜单
//        User user = LansTools.getUser();
//        List<Role> roles = user.getRoles();
//        List<Integer> list_roleIds = roles.stream().map(Role::getId).toList();
//        List<MenuRole> list_menuRoles = menuRoleService.list(new LambdaQueryWrapper<MenuRole>().in(MenuRole::getRoleId, list_roleIds));
//        List<Integer> list_user_menuIds = list_menuRoles.stream().map(MenuRole::getMenuId).toList();


        List<Menu> list_menus = menuService.listMenu(new QueryWrapper<Menu>()
                        .eq("parent_id", 0L)
                        .eq("deleteStatus", 0)
                        .last(" order by `rank` ASC")
        );
        List<Route> list_routes = new ArrayList<>();
        list_menus.forEach(menu -> {
            Route route = buildRoute(menu);
            list_routes.add(route);
        });
//        menu(list_routes, list_user_menuIds);
        menu(list_routes);

        //将目录下没有children的过滤掉
        List<Route> list_result_route = list_routes.stream().filter(route -> route.getChildren() != null && !route.getChildren().isEmpty()).toList();
        return list_routes;
    }

//    private void menu(List<Route> list_routes, List<Integer> list_user_menuIds) {
    private void menu(List<Route> list_routes) {
        list_routes.forEach(route -> {
            //这里获取的menu，必须是自己角色内的菜单
            List<Menu> list_menus_children = menuService.listMenu(new QueryWrapper<Menu>()
                    .eq("parent_id", route.getMenuId())
                    .ne("type", 2)
//                    .in("id", list_user_menuIds)////依据角色获取对应的菜单
                    .eq("deleteStatus", 0)
                    .last(" order by `rank` ASC")

            );
            if (CollUtil.isNotEmpty(list_menus_children)) {
                List<Route> list_child_routes = buildChildRoutes(list_menus_children);
                route.setChildren(list_child_routes);
//                menu(list_child_routes, list_user_menuIds);
                menu(list_child_routes);
            }

        });
    }

    private Route buildRoute(Menu menu) {
        Route route = new Route();
        route.setPath(menu.getPath());
        route.setName(menu.getName());
        route.setMenuId(menu.getId());
        route.setComponent(menu.getComponent());

        Route.Meta meta = new Route.Meta();
        meta.setTitle(menu.getTitle());
        meta.setIcon(menu.getIcon());
        meta.setShowLink(menu.getShowLink());
        meta.setRank(menu.getRank());
        meta.setActivePath(menu.getActivePath());
        meta.setKeepAlive(menu.isKeepAlive());


        if (menu.getType() == 1) { //1:菜单  0:目录
            //菜单里面需要有哪些角色才可以访问:前端拿到角色和登录账号的角色进行匹配
            //如果纯粹不返回roles,那么只要是返回的路由--全部都显示--不设置roles,那么就是全部显示
            //要是返回roles,那么前端会将账号的角色和菜单里面的角色进行匹配--有的话,才会显示
            //        meta.setRoles(null);
            meta.setRoles(menu.getRoles().stream().map(Role::getTag).collect(Collectors.toList()));

            //这里放的是用户的权限
            List<Permission> perms = LansTools.getUser().getPerms();
            meta.setAuths(perms.stream().map(Permission::getTag).collect(Collectors.toList()));
        }

        route.setMeta(meta);
        return route;
    }

    private List<Route> buildChildRoutes(List<Menu> list_menu) {
        List<Route> list_child = new ArrayList<>();
        list_menu.forEach(menu -> {
            Route route = buildRoute(menu);
            list_child.add(route);
        });
        return list_child;
    }

}
