package com.lans.scm.mapper;

import com.lans.scm.bean.Permission;
import com.lans.scm.bean.UserPerm;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author HP
* @description 针对表【user_perm】的数据库操作Mapper
* @createDate 2024-07-10 18:05:53
* @Entity com.lans.scm.bean.UserPerm
*/
public interface UserPermMapper extends BaseMapper<UserPerm> {

    @Select("select * from permission where id in (select permId from user_perm where userId = #{uid})")
    List<Permission> getPermListByUid(int uid);
}




