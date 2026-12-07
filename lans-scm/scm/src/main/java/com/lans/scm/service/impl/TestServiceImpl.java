package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.TestBean;
import com.lans.scm.bean.User;
import com.lans.scm.service.TestService;
import com.lans.scm.mapper.TestMapper;
import com.lans.scm.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
* @author HP
* @description 针对表【test】的数据库操作Service实现
* @createDate 2025-07-21 18:26:29
*/
@Service
public class TestServiceImpl extends ServiceImpl<TestMapper, TestBean>
    implements TestService{

    @Autowired
    UserService userService;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW,isolation = Isolation.READ_UNCOMMITTED)
    @Async
    public void updateA() {
        System.out.println("test3() 事务是否活跃: " + TransactionSynchronizationManager.isActualTransactionActive());
        System.out.println("test3() 事务名称: " + TransactionSynchronizationManager.getCurrentTransactionName());
        System.out.println("test3() 线程名称::"+ Thread.currentThread().getName());

        User user = userService.getById(425);
        System.out.println("===33====");
        System.out.println(user);
    }
}




