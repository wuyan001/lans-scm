package com.lans.scm.controller.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/task")
public class TaskController {
    @Autowired
    PretaskitemService pretaskitemService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    TaskService taskService;

    @Autowired
    GoodsSpuOptionValueService goodsSpuOptionValueService;
    @Autowired
    PretaskService pretaskService;
    @Autowired
    PretaskmainService pretaskmainService;
//    @Autowired
//    private TaskLlService taskLlService;


//    @PostMapping("/addTask")
//    @Transactional(rollbackFor = Exception.class)
//    public Result addTask(@RequestBody List<Task> list_tasks) {
//        int enterPriseId = LansTools.getEnterPriseId();
//        String scdd_code = "SCDD" + System.currentTimeMillis();
//        String scgd_code = "SCGD" + System.currentTimeMillis();
//
//        //1.创建pretaskitem
//        Pretaskitem pretaskitem = new Pretaskitem();
//        pretaskitem.setCode(scdd_code);
//        pretaskitem.setEnterpriseId(enterPriseId);
//        pretaskitemService.save(pretaskitem);
//        //2.创建task
//        for (Task task : list_tasks) {
//            task.setCode(scgd_code);
//            task.setPtiId(pretaskitem.getId());
//            task.setEnterpriseId(enterPriseId);
//            String simpleOptionValue = goodsSpuOptionValueService.getSimpleOptionValue(task.getGoodsId());
//            task.setSpec(simpleOptionValue);
//
//        }
//
//        taskService.saveBatch(list_tasks);
//
//        return Result.success();
//    }

    @GetMapping("/getPretaskOrMainWithTasks")
    public Result getPretaskOrMainWithTasks(@DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startTime,
                                            @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endTime,
                                            int currentPage, int pageSize) {
        //1.从task中查询ptId和ptmId---分组查看
        int enterPriseId = LansTools.getEnterPriseId();

        LambdaQueryWrapper<Task> wrapper = new LambdaQueryWrapper<Task>()
                .eq(Task::getEnterpriseId, enterPriseId)
                .ne(Task::getTaskCount, 0) //任务量不能是0----是0的话,就是全部领用的
                .between(Task::getCreateTime, startTime, endTime)
                .select(Task::getPtId, Task::getPtmId)//分字段选择
                .groupBy(Task::getPtId, Task::getPtmId);

        Page<Task> page = taskService.page(new Page<>(currentPage, pageSize), wrapper);
        ArrayList<Task> list_result = new ArrayList<>();
        long virtual_id = 1;
        for (Task task : page.getRecords()) {

            Task task_header = new Task();
            task_header.setId(virtual_id++);//虚拟构建---用于在pc端默认展开行
            //1.构建项目名称
            List<Task> list_tasks = new ArrayList<>();
            if (task.getPtId() != null) {
                task_header.setPtId(task.getPtId());
                Pretask pretask = pretaskService.getById(task.getPtId());
                task_header.setProjectName(pretask.getName());
                task_header.setCreateTime(pretask.getCreateTime());
                task_header.setCode(pretask.getCode());
                task_header.setCreateBy(pretask.getCreateBy());
                task_header.setUrgentLevel(pretask.getUrgentLevel());

                //设置关联关系
                task_header.setOrderSaleIds(pretask.getOrderSaleIds());
                task_header.setOrderItemSaleIds(pretask.getOrderItemSaleIds());
                list_tasks = taskService.lambdaQuery().eq(Task::getPtId, task.getPtId()).ne(Task::getTaskCount, 0).isNull(Task::getPtmId).list();

            } else if (task.getPtmId() != null) {
                task_header.setPtmId(task.getPtmId());
                Pretaskmain pretaskmain = pretaskmainService.getById(task.getPtmId());
                task_header.setProjectName(pretaskmain.getName());
                task_header.setCreateTime(pretaskmain.getCreateTime());
                task_header.setCode(pretaskmain.getCode());
                task_header.setCreateBy(pretaskmain.getCreateBy());
                task_header.setUrgentLevel(pretaskmain.getUrgentLevel());
                list_tasks = taskService.lambdaQuery().eq(Task::getPtmId, task.getPtmId()).ne(Task::getTaskCount, 0).isNull(Task::getPtId).list();
            }

            //每个任务计算---
            for (Task task2 : list_tasks) {
                //未领用的齐套量
                BigDecimal count_not_pickedout = task2.getTaskCount().subtract(task2.getPickedCount());
                task2.setNotPickCount(count_not_pickedout);
                //未入库数量计算-----已报工数量 - 已入库数量---中间件不需要入库
//                BigDecimal count_not_inbound = task2.getProducedCount().subtract(task2.getInboundCount());
//                task2.setNotInboundCount(count_not_inbound);

                //是最终任务---有需要入库的数量
                if (task2.getTotalNeedInboundCount().compareTo(BigDecimal.ZERO) > 0) {
                    //1.需要入库的数量  = 总的需要入库的数量 - 已经入库的数量
                    BigDecimal count_need_inbound = task2.getTotalNeedInboundCount().subtract(task2.getInboundCount());
                    //2.已生产的可用的数量大于需要入库的数量---
                    if (task2.getCanuseCount().compareTo(count_need_inbound) >= 0) {//可用数量大于需要入库的数量----可入库数量就是:需要入库的数量
                        task2.setCanInboundCount(count_need_inbound);
//                        task2.setCurrInboundCount(count_need_inbound);
                    } else {//可用数量 小于 需要入库的数量------需要入库的数量就是可用量
                        task2.setCanInboundCount(task2.getCanuseCount());
//                        task2.setCurrInboundCount(task2.getCanuseCount());//当前确定要入库的数量

                    }

                }


            }
            //每个任务计算未领用齐套量
            task_header.setList_tasks(list_tasks);
            list_result.add(task_header);
        }
        ;
        //list_result进行倒序按照时间排序
        list_result.sort(Comparator.comparing(Task::getCreateTime).reversed());
        page.setRecords(list_result);
        return Result.success(page);
    }

    @PostMapping("/bindWorkDeptAndUser")
    @Transactional(rollbackFor = Exception.class)
    public Result bindWorkDeptAndUser(@RequestBody List<Task> list_tasks) {
        for (Task task : list_tasks) {
            taskService.lambdaUpdate().set(Task::getWorkDeptId, task.getWorkDeptId())
                    .set(Task::getWorkDeptName, task.getWorkDeptName())
                    .set(Task::getWorkerUid, task.getWorkerUid())
                    .set(Task::getWorkerName, task.getWorkerName())
                    .eq(Task::getId, task.getId())
                    .update();
        }
        return Result.success();
    }

    @PostMapping("/pushDownTasks")
    @Transactional(rollbackFor = Exception.class)
    public Result pushDownTasks(@RequestBody List<Task> list_tasks) {
        String pushDownTime = DateUtils.get_hms();
        for (Task task : list_tasks) {
            task.setPushDownTime(pushDownTime);
            taskService.lambdaUpdate()
                    .set(Task::getPushDownTime, pushDownTime)
                    .in(Task::getId, list_tasks.stream().map(Task::getId).toList())
                    .update();
        }
        return Result.success();
    }
}
























