package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.UserRole;
import com.lans.scm.service.UserRoleService;
import com.lans.scm.mapper.UserRoleMapper;
import org.springframework.stereotype.Service;

/**
* @author HP
* @description 针对表【user_role】的数据库操作Service实现
* @createDate 2024-03-12 15:26:24
*/
@Service
public class UserRoleServiceImpl extends ServiceImpl<UserRoleMapper, UserRole>
    implements UserRoleService{

}




