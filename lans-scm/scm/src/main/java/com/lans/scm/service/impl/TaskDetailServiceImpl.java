package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.TaskDetail;
import com.lans.scm.common.TaskStatus;
import com.lans.scm.service.TaskDetailService;
import com.lans.scm.mapper.TaskDetailMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
* @author lsg
* @description 针对表【task_detail】的数据库操作Service实现
* @createDate 2026-02-02 11:21:49
*/
@Service
public class TaskDetailServiceImpl extends ServiceImpl<TaskDetailMapper, TaskDetail>
    implements TaskDetailService{

    @Override
    public BigDecimal getWorkUseHoursByTid(Long taskId) {
        List<TaskDetail> list_details = lambdaQuery().eq(TaskDetail::getTid, taskId)
                .isNotNull(TaskDetail::getCount) //需要两者都不为null才可以
                .isNotNull(TaskDetail::getWorkHour).list();
        BigDecimal total_workHours = list_details.stream().map(TaskDetail::getWorkHour).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
        return total_workHours;
    }
}




