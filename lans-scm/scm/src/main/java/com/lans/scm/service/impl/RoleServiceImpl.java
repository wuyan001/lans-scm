package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Role;
import com.lans.scm.bean.User;
import com.lans.scm.common.RoleTags;
import com.lans.scm.common.RoleType;
import com.lans.scm.service.RoleService;
import com.lans.scm.mapper.RoleMapper;
import com.lans.scm.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author HP
* @description 针对表【role】的数据库操作Service实现
* @createDate 2024-03-10 22:38:49
*/
@Service
public class RoleServiceImpl extends ServiceImpl<RoleMapper, Role>
    implements RoleService{

    @Autowired
    RoleMapper roleMapper;
    @Override
    public List<Role> getRolesByUserId(Integer userId) {
        return roleMapper.getRolesByUserId(userId);
    }

    @Override
    public List<String> getStrRolesByUserId(Integer userId) {
        List<Role> list = getRolesByUserId(userId);
        if (!list.isEmpty()){
         return list.stream().map(Role::getTag).toList();
        }
        return List.of("");
    }

    @Override
    public Role getRoleByTag(String tag) {
      return   roleMapper.getRoleByTag(tag);
    }

    @Override
    public boolean isRoleByUid(Integer uid, String roleTag) {
        List<Role> list_user_roles = getRolesByUserId(uid);
        return list_user_roles.stream().anyMatch(role -> role.getTag().equals(roleTag));
    }

    @Override
    public int getRoleTypeByUid(Integer uid) {
        int roleType = 0 ;
        if (isRoleByUid(uid, RoleTags.DKDHY)){
            roleType = RoleType.DK;
        }else if (isRoleByUid(uid, RoleTags.CSZ)){ //厨师长--使用门店
            roleType = RoleType.MD;
        }else if (isRoleByUid(uid, RoleTags.GYS)){//供应商
            roleType = RoleType.GYS;
        }else if (isRoleByUid(uid, RoleTags.PSZX)){//配送中心
            roleType = RoleType.PSZX;
        } else if (isRoleByUid(uid, RoleTags.CGY)){//采购---总部采购
            roleType = RoleType.CG;
        }else if (isRoleByUid(uid, RoleTags.JGZX)){//加工中心
            roleType = RoleType.JGZX;
        }
        return  roleType;
    }

    @Override
    public List<Role> getSelectedRolesByMenuId(Long menuId) {
        return roleMapper.getSelectedRolesByMenuId(menuId);
    }
}




