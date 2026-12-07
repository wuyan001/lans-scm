package com.lans.scm.mapper;

import com.lans.scm.bean.Role;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author HP
* @description 针对表【role】的数据库操作Mapper
* @createDate 2024-03-10 22:38:49
* @Entity com.lans.scm.bean.Role
*/
public interface RoleMapper extends BaseMapper<Role> {

    @Select("SELECT r.* FROM ROLE r   INNER JOIN user_role ur ON r.id = ur.`roleId` WHERE  ur.`userId` = #{userId}")
    List<Role> getRolesByUserId(Integer userId);

    List<Role> getSelectedRolesByMenuId(@Param(value = "menuId")Long menuId);

    @Select("select * from role where tag = #{tag}")
    Role getRoleByTag(String tag);
}




