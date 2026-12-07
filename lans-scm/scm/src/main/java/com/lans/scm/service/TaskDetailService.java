package com.lans.scm.service;

import com.lans.scm.bean.TaskDetail;
import com.baomidou.mybatisplus.extension.service.IService;

import java.math.BigDecimal;

/**
* @author lsg
* @description 针对表【task_detail】的数据库操作Service
* @createDate 2026-02-02 11:21:49
*/
public interface TaskDetailService extends IService<TaskDetail> {

    public BigDecimal getWorkUseHoursByTid(Long taskId);
}
