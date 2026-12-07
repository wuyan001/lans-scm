package com.lans.scm.service;

import com.lans.scm.bean.Permission;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lans.scm.bean.Role;

import java.util.List;

/**
* @author HP
* @description 针对表【permission】的数据库操作Service
* @createDate 2024-03-10 22:33:00
*/
public interface PermissionService extends IService<Permission> {

    List<Permission> getPermListByRoles(List<Role> list_roles);
    List<Permission> getPermListByRoleId(int roleId);
    List<Permission> getPermListByUid(int uid);

    Permission getPermByTag(String tag);



}
