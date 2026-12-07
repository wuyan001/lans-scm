package com.lans.scm.service;

import com.lans.scm.bean.Enterprise;
import com.baomidou.mybatisplus.extension.service.IService;
import org.springframework.stereotype.Service;

/**
* @author HP
* @description 针对表【enterprise】的数据库操作Service
* @createDate 2024-06-26 10:41:21
*/
public interface EnterpriseService extends IService<Enterprise> {

   //判断是否到期了
    boolean isExpire(int enterpriseId);
}
