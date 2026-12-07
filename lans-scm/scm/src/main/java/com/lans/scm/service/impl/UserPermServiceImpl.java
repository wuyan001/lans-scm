package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Permission;
import com.lans.scm.bean.UserPerm;
import com.lans.scm.service.UserPermService;
import com.lans.scm.mapper.UserPermMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author HP
* @description 针对表【user_perm】的数据库操作Service实现
* @createDate 2024-07-10 18:05:53
*/
@Service
public class UserPermServiceImpl extends ServiceImpl<UserPermMapper, UserPerm>
    implements UserPermService{
    @Autowired
    UserPermMapper userPermMapper;

    @Override
    public List<Permission> getPermListByUid(int uid) {
        return userPermMapper.getPermListByUid(uid);
    }
}




