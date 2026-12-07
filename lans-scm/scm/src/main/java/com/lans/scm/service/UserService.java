package com.lans.scm.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lans.scm.bean.User;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.List;

/**
* @author HP
* @description 针对表【user】的数据库操作Service
* @createDate 2024-01-25 16:04:12
*/
public interface UserService extends IService<User>, UserDetailsService {

    IPage<User> listPage(Page<User> userPage, QueryWrapper<User> queryWrapper);

    List<User>listByDeptIdAndRole(long deptId,String role_tag);
    List<User> getUsersByRole(String roleTag);
    List<User> getUsersByRole(String roleTag,int enterpriseId);



}
