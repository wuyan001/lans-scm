package com.lans.scm;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.RoleTags;
import com.lans.scm.mapper.OrderMapper;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@SpringBootTest
class ScmApplicationTests {

    @Autowired
    EnterpriseService enterpriseService;
    @Autowired
    DeptService deptService;
    @Autowired
    RoleService roleService;
    @Autowired
    UserService userService;
    @Autowired
    UserRoleService userRoleService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    TaskService taskService;


    /**
     * 将已有所有企业--增加加工中心---数据库----加工中心,增加仓库
     */
    @Test
    void contextLoads() {

    }

    @Test
    public void test2(){
        //1.从task获取pretask和pretaskmain
//        LambdaQueryWrapper<Task> wrapper = new LambdaQueryWrapper<Task>()
//                .eq(Task::getEnterpriseId, 10);
//        wrapper.between(Task::getCreateTime, "2025-11-23", "2026-02-11")
//                .select(Task::getPtId, Task::getPtmId)
//                .groupBy(Task::getPtId, Task::getPtmId);
//
//        Page<Task> page = taskService.page(new Page<>(1, 500), wrapper);
//        for (Task record : page.getRecords()) {
//            System.out.println(record);
//        }
    }

}
