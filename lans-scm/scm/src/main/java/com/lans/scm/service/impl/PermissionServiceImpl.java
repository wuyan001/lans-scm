package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Permission;
import com.lans.scm.bean.Role;
import com.lans.scm.bean.RolePerm;
import com.lans.scm.service.PermissionService;
import com.lans.scm.mapper.PermissionMapper;
import com.lans.scm.service.RolePermService;
import com.lans.scm.service.RoleService;
import com.lans.scm.service.UserPermService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
* @author HP
* @description 针对表【permission】的数据库操作Service实现
* @createDate 2024-03-10 22:33:00
*/
@Service
public class PermissionServiceImpl extends ServiceImpl<PermissionMapper, Permission> implements PermissionService{

    @Autowired
    RolePermService rolePermService;
    @Autowired
    UserPermService userPermService;
    @Autowired
    PermissionMapper permissionMapper;


    /**
     * 依据角色获取权限
     * 权限为最底层权限,并且去重
     */
    @Override
    public List<Permission> getPermListByRoles(List<Role> list_roles){
        //获取权限
        List<Permission> list_perms = new ArrayList<>();
        list_roles.forEach(role->{
            List<RolePerm> list_roleperm = rolePermService.list(new QueryWrapper<RolePerm>().eq("roleId", role.getId()));
            list_roleperm.forEach(item ->{
                addperms(item.getPermId(),list_perms);
            });
        });
        // 去除重复的 Permission 对象
        List<Permission> list_perms_result = list_perms.stream()
                .collect(Collectors.toMap(Permission::getId, p -> p, (existing, replacement) -> existing))
                .values()
                .stream()
                .toList();
        return  list_perms_result;
    }


    @Override
    public List<Permission> getPermListByRoleId(int roleId){
        ArrayList<Permission> list_perms = new ArrayList<>();
        List<RolePerm> list_roleperm = rolePermService.list(new QueryWrapper<RolePerm>().eq("roleId", roleId));
        list_roleperm.forEach(item ->{
            addperms(item.getPermId(),list_perms);
        });
        return  list_perms;
    }

    @Override
    public List<Permission> getPermListByUid(int uid) {
        return   userPermService.getPermListByUid(uid);
    }

    @Override
    public Permission getPermByTag(String tag) {
        return permissionMapper.getPermByTag(tag);
    }


    /**
     * 查询他下方所属的所有权限
     */
    private void addperms(int permId,List<Permission> list){
        Permission perm = getOne(new QueryWrapper<Permission>().eq("id", permId));
        if (perm.getType() == 0 && perm.getParentId() == 0 ){ //所有权限
            List<Permission> list_all = list(new QueryWrapper<Permission>().eq("type", 1));
            list.addAll(list_all);
        } else if (perm.getType() == 0){ //权限类别
            List<Permission> list_perms = list(new QueryWrapper<Permission>().eq("parentId", perm.getId()));
            list_perms.forEach(permm->{
                addperms(permm.getId(),list);
            });

        }else if (perm.getType() ==1){//普通权限
            list.add(perm);
        }

    }

}




