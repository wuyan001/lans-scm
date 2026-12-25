package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.*;
import com.lans.scm.common.RoleTags;
import com.lans.scm.service.*;
import com.lans.scm.mapper.UserMapper;
import com.lans.scm.util.LansTools;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * @author HP
 * @description 针对表【user】的数据库操作Service实现
 * @createDate 2024-01-25 16:04:12
 */
@Service
@Slf4j
public class UserServiceImpl extends ServiceImpl<UserMapper, User>
        implements UserService {
    @Autowired
    UserMapper userMapper;
    @Autowired
    RoleService roleService;
    @Autowired
    PermissionService permissionService;
    @Autowired
    UserRoleService userRoleService;
    @Autowired
    EnterpriseService enterpriseService;


    /**
     * 1.在这里设置了user到security中
     * Authentication auth = SecurityContextHolder.getContext().getAuthentication();
     * User user = (User) auth.getPrincipal();
     * <p>
     * 2.token中也设置了
     * 将auth设置到token中
     * 那么将token解析为auth,从auth中就可以获取到user
     * <p>
     * 3.校验token时也设置了
     * 校验token通过后,从token中解析出auth,然后将auth设置给security
     * SecurityContextHolder.getContext().setAuthentication(jwtAuthentication);
     * 那么也可以通过auth获取到user
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userMapper.queryByUserName(username);
        //判断是否到期了
        if (user == null) {
            log.error("用户未找到");
            throw new UsernameNotFoundException("用户未找到");
        }
        //获取user角色
        List<Role> list_roles = roleService.getRolesByUserId(user.getId());
        //回填所属企业类型（所属行业）
        Enterprise enterprise = enterpriseService.getById(user.getEnterpriseId());
        if (enterprise != null) {
            user.setEnterpriseType(enterprise.getEnterpriseType());
        }
        List<String> list_roles_s = list_roles.stream().map(Role::getTag).toList();
        user.setRoles(list_roles);
        //获取用户权限
        List<Permission> list_perms = permissionService.getPermListByUid(user.getId());
//        List<String> list_perm_s = list_perms.stream().map(Permission::getTag).toList();
        user.setPerms(list_perms);

        user.setAuthorities(AuthorityUtils.createAuthorityList(list_roles_s));//角色--也可以添加权限--authorities是一个list<stirng>类型
        return user;
    }

    @Override
    public IPage<User> listPage(Page<User> userPage, QueryWrapper<User> queryWrapper) {
        return userMapper.listPage(userPage, queryWrapper);
    }

    @Override
    public List<User> listByDeptIdAndRole(long deptId, String role_tag) {
        return userMapper.listByDeptIdAndRole(deptId, role_tag);
    }

    @Override
    public List<User> getUsersByRole(String roleTag) {
        List<User> list_users = new ArrayList<>();
        //获取角色
        Role role_cgy = roleService.getRoleByTag(roleTag);
        //获取用户角色
        List<UserRole> list_user_role = userRoleService.list(new QueryWrapper<UserRole>()
                .eq("roleId", role_cgy.getId())
                .eq("enterpriseId", LansTools.getEnterPriseId()));
        //获取用户
        list_user_role.forEach(userRole ->{
            User user = getById(userRole.getUserId());
            list_users.add(user);
        });
        return  list_users;
    }

    @Override
    public List<User> getUsersByRole(String roleTag, int enterpriseId) {
        List<User> list_users = new ArrayList<>();
        //获取角色
        Role role_cgy = roleService.getRoleByTag(roleTag);
        //获取用户角色
        List<UserRole> list_user_role = userRoleService.list(new QueryWrapper<UserRole>()
                .eq("roleId", role_cgy.getId())
                .eq("enterpriseId",enterpriseId));
        //获取用户
        list_user_role.forEach(userRole ->{
            User user = getById(userRole.getUserId());
            list_users.add(user);
        });
        return  list_users;
    }


}




