package com.lans.scm.service;

import com.lans.scm.bean.Permission;
import com.lans.scm.bean.UserPerm;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
* @author HP
* @description 针对表【user_perm】的数据库操作Service
* @createDate 2024-07-10 18:05:53
*/
public interface UserPermService extends IService<UserPerm> {

    List<Permission> getPermListByUid(int uid);
}
