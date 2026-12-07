package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Task;
import com.lans.scm.service.TaskService;
import com.lans.scm.mapper.TaskMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
* @author lsg
* @description 针对表【task】的数据库操作Service实现
* @createDate 2025-12-31 19:42:35
*/
@Service
public class TaskServiceImpl extends ServiceImpl<TaskMapper, Task>
    implements TaskService{

    @Override
    public Task queryTaskByGoodsIdAndPtmOrPtId(Long ptmId, Long ptId, Integer goodsId) {
        if (ptmId != null ){
            //理论应当只能查出一个条目来---因为mrp下发任务时候会去重的
            List<Task> list_self_tasks = lambdaQuery().eq(Task::getPtmId, ptmId).eq(Task::getGoodsId, goodsId).list();
            if (!list_self_tasks.isEmpty()){
                Task first_task = list_self_tasks.get(0);
//                if (first_task.getTotalNeedInboundCount().compareTo(BigDecimal.ZERO)==0){//等于0那么就是中间部件
//                      return first_task;
//                }
                return first_task;
            }
        }else if (ptId != null){
            //理论应当只能查出一个条目来---因为mrp下发任务时候会去重的
            List<Task> list_self_tasks = lambdaQuery().eq(Task::getPtId, ptId).eq(Task::getGoodsId, goodsId).list();
            if (!list_self_tasks.isEmpty()){
                Task first_task = list_self_tasks.get(0);
//                if (first_task.getTotalNeedInboundCount().compareTo(BigDecimal.ZERO)==0){//等于0那么就是中间部件
//                     return first_task;
//                }
                return first_task;
            }
        }
        return null;
    }

}




