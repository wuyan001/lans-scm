package com.lans.scm.service;

import com.lans.scm.bean.Task;
import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author lsg
* @description 针对表【task】的数据库操作Service
* @createDate 2025-12-31 19:42:35
*/
public interface TaskService extends IService<Task> {
    Task queryTaskByGoodsIdAndPtmOrPtId(Long ptmId, Long ptId, Integer goodsId);
}
