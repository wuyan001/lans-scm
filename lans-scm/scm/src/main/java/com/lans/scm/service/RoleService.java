package com.lans.scm.service;

import com.lans.scm.bean.Role;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
* @author HP
* @description 针对表【role】的数据库操作Service
* @createDate 2024-03-10 22:38:49
*/
public interface RoleService extends IService<Role> {

     List<Role> getRolesByUserId(Integer userId) ;
     List<String> getStrRolesByUserId(Integer userId) ;
      Role getRoleByTag(String tag) ;

     boolean isRoleByUid(Integer userId, String roleTag) ;
     int getRoleTypeByUid(Integer userId) ;

    List<Role>  getSelectedRolesByMenuId(Long menuId);

}
