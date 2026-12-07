package com.lans.scm.service;

import com.lans.scm.bean.TestBean;
import com.baomidou.mybatisplus.extension.service.IService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
* @author HP
* @description 针对表【test】的数据库操作Service
* @createDate 2025-07-21 18:26:29
*/
public interface TestService extends IService<TestBean> {



    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Async

    public void updateA();
}
