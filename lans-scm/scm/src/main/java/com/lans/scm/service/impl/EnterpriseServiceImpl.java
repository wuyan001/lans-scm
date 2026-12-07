package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Enterprise;
import com.lans.scm.service.EnterpriseService;
import com.lans.scm.mapper.EnterpriseMapper;
import com.lans.scm.util.DateUtils;
import org.springframework.stereotype.Service;

import java.util.Date;

/**
* @author HP
* @description 针对表【enterprise】的数据库操作Service实现
* @createDate 2024-06-26 10:41:21
*/
@Service
public class EnterpriseServiceImpl extends ServiceImpl<EnterpriseMapper, Enterprise>
    implements EnterpriseService{

    @Override
    public boolean isExpire(int enterpriseId) {
        Enterprise enterprise = getById(enterpriseId);
        Date date_curr = new Date();
       return  enterprise.getExpireTime().before(date_curr);
    }
}




