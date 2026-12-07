package com.lans.scm.service;

import com.lans.scm.bean.Unit;
import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author HP
* @description 针对表【unit】的数据库操作Service
* @createDate 2024-02-02 11:51:45
*/
public interface UnitService extends IService<Unit> {
    int findIdByName(String wd);




}
