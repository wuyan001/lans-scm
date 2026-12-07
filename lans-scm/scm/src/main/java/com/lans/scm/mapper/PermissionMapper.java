package com.lans.scm.mapper;

import com.lans.scm.bean.Permission;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

/**
* @author HP
* @description 针对表【permission】的数据库操作Mapper
* @createDate 2024-03-10 22:33:00
* @Entity com.lans.scm.bean.Permission
*/
public interface PermissionMapper extends BaseMapper<Permission> {

    @Select("select * from permission where tag = #{tag}")
    Permission getPermByTag(String tag);
}




