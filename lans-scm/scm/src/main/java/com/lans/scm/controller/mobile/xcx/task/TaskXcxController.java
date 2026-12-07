package com.lans.scm.controller.mobile.xcx.task;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.OrderExecuteState;
import com.lans.scm.common.TaskStatus;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderSaleState;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("xcx/task")
public class TaskXcxController {
    @Autowired
    private PretaskService pretaskService;
    @Autowired
    TaskService taskService;
    @Autowired
    PretaskmainService pretaskmainService;
    @Autowired
    TaskDetailService taskDetailService;
    @Autowired
    UserService userService;
    @Autowired
    OrderItemSaleService orderItemSaleService;

    /**
     * 本月/上月
     */
    @GetMapping("/listTask")
    public Result listTask(int dateType, int uid, int enterPriseId) {
        LocalDate startTime = null;
        LocalDate endTime = null;
        if (dateType == 1) {//本月
            //本月1号到月末
            startTime = LocalDate.now().withDayOfMonth(1);
            //下个月的第一天
            endTime = LocalDate.now().plusMonths(1).withDayOfMonth(1);

        } else if (dateType == 2) {//上月
            //上个月的第一天
            startTime = LocalDate.now().minusMonths(1).withDayOfMonth(1);
            //本月1号到月末
            endTime = LocalDate.now().withDayOfMonth(1);
        }
        LambdaQueryWrapper<Task> wrapper = new LambdaQueryWrapper<Task>()
                .eq(Task::getEnterpriseId, enterPriseId)
                .between(Task::getCreateTime, startTime, endTime)
                .eq(Task::getWorkerUid, uid)//特定人员
                .isNotNull(Task::getPushDownTime)//不为null---已下推--必须是下推后才可以显示
                .select(Task::getPtId, Task::getPtmId)
                .groupBy(Task::getPtId, Task::getPtmId);

        List<Task> list_tasks2 = taskService.list(wrapper);
        ArrayList<Task> list_result = new ArrayList<>();
        for (Task task : list_tasks2) {
            Task task_header = new Task();
            List<Task> list_tasks = new ArrayList<>();
            if (task.getPtmId() != null) {
                task_header.setPtmId(task.getPtmId());
                Pretaskmain pretaskmain = pretaskmainService.getById(task.getPtmId());
                task_header.setProjectName(pretaskmain.getName());
                task_header.setCreateTime(pretaskmain.getCreateTime());
                task_header.setCode(pretaskmain.getCode());
                task_header.setCreateBy(pretaskmain.getCreateBy());
                task_header.setUrgentLevel(pretaskmain.getUrgentLevel());
                list_tasks = taskService.lambdaQuery().eq(Task::getPtmId, task.getPtmId()).eq(Task::getWorkerUid, uid).isNull(Task::getPtId).list();
            } else if (task.getPtId() != null) {
                task_header.setPtId(task.getPtId());
                Pretask pretask = pretaskService.getById(task.getPtId());
                task_header.setProjectName(pretask.getName());
                task_header.setCreateTime(pretask.getCreateTime());
                task_header.setCode(pretask.getCode());
                task_header.setCreateBy(pretask.getCreateBy());
                task_header.setUrgentLevel(pretask.getUrgentLevel());
                list_tasks = taskService.lambdaQuery().eq(Task::getPtId, task.getPtId()).eq(Task::getWorkerUid, uid).isNull(Task::getPtmId).list();
            }
            if (list_tasks.isEmpty()) {
                continue;
            }
            //1.计算总工时
            BigDecimal total_workHour = list_tasks.stream().map(Task::getWorkHour).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
            task_header.setTotal_workHour(total_workHour);
            //2.创建时间
            task_header.setCreateTimeMd(DateUtils.date2string4(task_header.getCreateTime()));
            //3.摘要
            //摘要:共4个生产任务(未启动:0,挂起:1,生产中:1,已完成:2)
            //a.未开始
            int count_notstart = 0;
            int count_pause = 0;
            int count_producing = 0;
            int count_completed = 0;
            for (Task task2 : list_tasks) {
                if (task2.getStatus() == TaskStatus.notstart) {
                    count_notstart++;
                } else if (task2.getStatus() == TaskStatus.pause) {
                    count_pause++;
                } else if (task2.getStatus() == TaskStatus.processing) {
                    count_producing++;
                } else if (task2.getStatus() == TaskStatus.finish) {
                    count_completed++;
                }
            }
            String zhaiyao = "共" + list_tasks.size() + "个生产任务(" + "未启动:" + count_notstart + ",挂起:" + count_pause + ",生产中:" + count_producing + ",已完成:" + count_completed + ")";
            task_header.setZhaiyao(zhaiyao);
            //4.进度----已完成的任务数/总任务数
            BigDecimal progress = BigDecimal.valueOf(count_completed).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(list_tasks.size()), 2, RoundingMode.HALF_UP);
            task_header.setProgress(progress);
            task_header.setList_tasks(list_tasks);
            list_result.add(task_header);
        }
        ;

        return Result.success(list_result);
    }

    @GetMapping("/listTaskByPtOrPtm")
    public Result listTaskByPtOrPtm(@RequestParam(name = "ptId", required = false) Long ptId, @RequestParam(name = "ptmId", required = false) Long ptmId, int uid) {
        Task task_header = new Task();
        String projectName = "";
        LambdaQueryWrapper<Task> wrapper = new LambdaQueryWrapper<Task>()
                .eq(Task::getWorkerUid, uid)
                .ne(Task::getTaskCount,0)//任务量不为0的----否则是全部领用
                .isNotNull(Task::getPushDownTime);//必须是已下推的才可以
        if (ptmId != null) {
            Pretaskmain pretaskmain = pretaskmainService.getById(ptmId);
            projectName = pretaskmain.getName();
            wrapper.eq(Task::getPtmId, ptmId);
        } else if (ptId != null) {
            Pretask pretask = pretaskService.getById(ptId);
            projectName = pretask.getName();
            wrapper.eq(Task::getPtId, ptId);
        }
        List<Task> list = taskService.list(wrapper);
        //总工时
        BigDecimal total_work_hours = new BigDecimal("0");
        BigDecimal total_used_work_hours = new BigDecimal("0");//已用工时
        for (Task task : list) {
            //1.计算进度
            task.setProgress(task.getProducedCount().multiply(BigDecimal.valueOf(100)).divide(task.getTaskCount(), 2, RoundingMode.HALF_UP));
            //2.状态
            String statusName = TaskStatus.getTaskStatusName(task.getStatus());
            task.setStatusName(statusName);
            //3.总工时
            total_work_hours = total_work_hours.add(task.getWorkHour());
            //4.已用工时---单个任务的已用工时
            BigDecimal workUseHours = taskDetailService.getWorkUseHoursByTid(task.getId());//计算任务的已用工时
            String str_d_h_m = DateUtils.convertToDaysHoursMinutes(workUseHours); //正常是需要进行计算的
            task.setTotal_usedWorkHour_str(str_d_h_m);
            total_used_work_hours = total_used_work_hours.add(workUseHours);//已用总工时
        }
        task_header.setProjectName(projectName);
        task_header.setTotal_workHour(total_work_hours);//总工时
        task_header.setTotal_usedWorkHour(total_used_work_hours);//已用工时
        task_header.setList_tasks(list);
        return Result.success(task_header);
    }

    @GetMapping("/getById")
    public Result getById(Long id) {
        Task task = taskService.getById(id);
        //1.计算未完成量
        task.setCountUnFinished(task.getTaskCount().subtract(task.getProducedCount()));
        //2.状态
        String statusName = TaskStatus.getTaskStatusName(task.getStatus());
        task.setStatusName(statusName);
        //3.获取记录
        List<TaskDetail> list_records = getTaskRecords(id);
        //4.设置记录
        BigDecimal workUseHours = new BigDecimal("0");
        for (TaskDetail record : list_records) {
            if (record.getStatus() == TaskStatus.processing) {
                record.setStatus_str("启动生产");

            } else if (record.getStatus() == TaskStatus.pause) { //下班,暂停,提交生产
                if (record.getCount() != null) {
                    record.setStatus_str("提交生产");
                    record.setPs_color("blue");
                } else {
                    record.setStatus_str("暂停生产");
                    record.setPs_color("gray");
                }
            } else if (record.getStatus() == TaskStatus.finish) {
                record.setStatus_str("完成生产");
                record.setPs_color("blue");
            }
//            if (record.getCount() != null){
//                workUseHours = workUseHours.add(record.getWorkHour()); //record.getWorkHour()--workHour可能为null
//            }
            if (record.getStatus() == TaskStatus.processing) {
                if (record.getWorkHour() != null) {
                    workUseHours = workUseHours.add(record.getWorkHour());
                }

            }
        }
        task.setList_records(list_records);
        task.setTotal_usedWorkHour(workUseHours);
        return Result.success(task);
    }

    @GetMapping("/startTask")
    @Transactional(rollbackFor = Exception.class)
    public Result startTask(Long tid, int uid) {
        Task task = taskService.getById(tid);
        //1.启动生产---获取最后一条数据
        TaskDetail detail_last = taskDetailService.lambdaQuery()
                .eq(TaskDetail::getTid, tid)
                .eq(TaskDetail::getUid, uid)
                .orderByDesc(TaskDetail::getId)
                .last("limit 1").oneOpt().orElse(null);
        Date date_curr = new Date();

        if (detail_last != null) {//开始--不需有上一条--如果有的话,上一条一定是暂停中
            if (detail_last.getStatus() != TaskStatus.pause) {
                return Result.error("请勿重复启动生产任务");
            }
            //计算暂停时间
//            LocalDateTime localDateTime_start = detail_last.getStartTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
//            LocalDateTime localDateTime_end = date_curr.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
//            double workHours = Duration.between(localDateTime_start, localDateTime_end).toMinutes() / 60.0;//工时
//            BigDecimal workHours_b = new BigDecimal(Double.toString(workHours)).setScale(2, RoundingMode.HALF_UP);
            BigDecimal workHours_b = DateUtils.calBetweenHours(detail_last.getStartTime(), date_curr);

            //3.更新上条记录的信息
            detail_last.setEndTime(date_curr);
            detail_last.setWorkHour(workHours_b);
            taskDetailService.updateById(detail_last);
        }
        //2.插入一条数据
        User user = userService.getById(uid);
        TaskDetail detail = new TaskDetail();
        detail.setTid(tid);
        detail.setUid(uid);
        detail.setOrderSaleIds(task.getOrderSaleIds());
        detail.setOrderItemSaleIds(task.getOrderItemSaleIds());
        detail.setGoodsId(task.getGoodsId());
        detail.setStartTime(date_curr);
        detail.setUName(user.getNickname());
        detail.setStatus(TaskStatus.processing); //状态为生产中
        taskDetailService.save(detail);

        //更新销售详单的状态
        if (!StrUtil.isEmptyIfStr(task.getOrderItemSaleIds())) {
            List<Long> list_orderItemSale_ids = Arrays.stream(task.getOrderItemSaleIds().split(",")).map(Long::valueOf).toList();
            orderItemSaleService.lambdaUpdate()
                    .eq(OrderItemSale::getProcessState, OrderSaleState.PROCESS_INIT)
                    .set(OrderItemSale::getProcessState, OrderSaleState.PROCESS_ING)
                    .in(OrderItemSale::getId, list_orderItemSale_ids).update();
        }


        //3.修改原来task的状态
        boolean update = taskService.lambdaUpdate().set(Task::getStatus, TaskStatus.processing).eq(Task::getId, tid).update();
        return Result.success();
    }

    @PostMapping("/pauseTask")
    @Transactional(rollbackFor = Exception.class)
    public Result pauseTask(@RequestBody TaskDetail taskDetail) {
        Long tid = taskDetail.getTid();
        Integer uid = taskDetail.getUid();
        Task task = taskService.getById(tid);
        //1.暂停生产---获取最后一条数据
        TaskDetail detail_last = taskDetailService.lambdaQuery()
                .eq(TaskDetail::getTid, tid)
                .eq(TaskDetail::getUid, uid)
                .orderByDesc(TaskDetail::getId)
                .last("limit 1").oneOpt().orElse(null);
        if (detail_last == null || detail_last.getStatus() != TaskStatus.processing) {//暂停必须得有上一条
            return Result.error("当前任务无法暂停,请联系开发人员");
        }
        //2.计算上一条的工时---上一条一定是生产中
        Date date_curr = new Date();
//        LocalDateTime localDateTime_start = detail_last.getStartTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
//        LocalDateTime localDateTime_end = date_curr.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
//        double workHours = Duration.between(localDateTime_start, localDateTime_end).toMinutes() / 60.0;//工时
//        BigDecimal workHours_b = new BigDecimal(Double.toString(workHours)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal workHours_b = DateUtils.calBetweenHours(detail_last.getStartTime(), date_curr);

        //3.更新上条记录的信息
        detail_last.setEndTime(date_curr);
        detail_last.setWorkHour(workHours_b);
        taskDetailService.updateById(detail_last);

        //4.插入一条数据
        User user = userService.getById(uid);
        TaskDetail detail = new TaskDetail();
        detail.setTid(tid);
        detail.setOrderSaleIds(task.getOrderSaleIds());
        detail.setOrderItemSaleIds(task.getOrderItemSaleIds());
        detail.setUid(uid);
        detail.setGoodsId(task.getGoodsId());
        detail.setStartTime(date_curr);
        detail.setUName(user.getNickname());
        detail.setPs(taskDetail.getPs());//暂停原因
        detail.setStatus(TaskStatus.pause); //状态为暂停
        taskDetailService.save(detail);


        //5.修改原来task的状态
        boolean update = taskService.lambdaUpdate().set(Task::getStatus, TaskStatus.pause).eq(Task::getId, tid).update();

        return Result.success();
    }

    @PostMapping("/submitTask")
    @Transactional(rollbackFor = Exception.class)
    public Result submitTask(@RequestBody TaskDetail taskDetail) {
        BigDecimal count = taskDetail.getCount();
        Long tid = taskDetail.getTid();
        Integer uid = taskDetail.getUid();

        if (count == null || count.compareTo(BigDecimal.ZERO) <= 0) {
            return Result.error("报工数量不能小于0");
        }

        Task task = taskService.getById(tid);

        //1.先校验---是否完成领料---检查领料情况是否可支持当前报工数量
        //a.先计算可报工数量
        BigDecimal count_can_submit = task.getPickedCount().subtract(task.getProducedCount());
        if (count.compareTo(count_can_submit) > 0) {
            return Result.error("当前领料,最大可报工数量是:" + count_can_submit.toPlainString());
        }

        //1.获取最后一条数据
        TaskDetail detail_last = taskDetailService.lambdaQuery()
                .eq(TaskDetail::getTid, tid)
                .eq(TaskDetail::getUid, uid)
                .orderByDesc(TaskDetail::getId)
                .last("limit 1").oneOpt().orElse(null);
        //进行校验
        if (detail_last == null || detail_last.getStatus() != TaskStatus.processing) {
            return Result.error("生产记录发生错误,请联系开发人员");
        }
        //报工数量检查
        BigDecimal count_task_submit = task.getProducedCount().add(count);
        if (count_task_submit.compareTo(task.getTaskCount()) > 0) {
            return Result.error("报工数量超标,请检查!");
        }


        //1.进行提交的逻辑
        //a.状态计算
        int taskStatus = TaskStatus.pause;
        if (count_task_submit.compareTo(task.getTaskCount()) >= 0) {//任务未完成
            taskStatus = TaskStatus.finish;
        }
        task.setStatus(taskStatus); //设置状态
        //a.计算生产时间
        Date date_curr = new Date();
//        LocalDateTime localDateTime_start = detail_last.getStartTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
//        LocalDateTime localDateTime_end = date_curr.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
//        double workHours = Duration.between(localDateTime_start, localDateTime_end).toMinutes() / 60.0;//工时
//        BigDecimal workHours_b = new BigDecimal(Double.toString(workHours)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal workHours_b = DateUtils.calBetweenHours(detail_last.getStartTime(), date_curr);
        //b.更新上条记录的信息
        detail_last.setEndTime(date_curr);
        detail_last.setWorkHour(workHours_b);
        if (taskStatus == TaskStatus.finish) {
            detail_last.setStatus(TaskStatus.finish);
            detail_last.setPs("数量:" + count);
            detail_last.setCount(count);
        }
        taskDetailService.updateById(detail_last);

        //2.插入一条数据
        if (taskStatus != TaskStatus.finish) {
            User user = userService.getById(uid);
            TaskDetail detail = new TaskDetail();
            detail.setTid(tid);
            detail.setUid(uid);
            detail.setOrderSaleIds(task.getOrderSaleIds());
            detail.setOrderItemSaleIds(task.getOrderItemSaleIds());
            detail.setGoodsId(task.getGoodsId());
            detail.setStartTime(date_curr);
            detail.setUName(user.getNickname());
            detail.setCount(count);//报工数量
            detail.setStatus(taskStatus); //状态为暂停了或者已结束
            detail.setPs("数量:" + count);
            taskDetailService.save(detail);
        }
        //3.修改原来task的状态和重新计算数量
//        task.setProducedCount(count_task_submit);//已报工数量
//        task.setStatus(taskStatus);//状态设置
        //3.进行原任务更新

        //可用数量计算

        BigDecimal count_can_use = task.getCanuseCount().add(count);
        boolean update = taskService.lambdaUpdate()
                .set(Task::getStatus, taskStatus)
                .set(Task::getProducedCount, count_task_submit) //已报工数量
                .set(Task::getCanuseCount, count_can_use)//可用数量计算
                .eq(Task::getId, tid).update();


        //3.给独立需要更新订单执行进度
        List<Pretask> list_pretask = null;
//        if (task.getStatus() == TaskStatus.finish) {
//            if (task.getPtmId() != null) {
//                list_pretask = pretaskService.lambdaQuery().eq(Pretask::getPtmId, task.getPtmId()).list();
//            } else {
//                list_pretask = pretaskService.lambdaQuery().eq(Pretask::getId, task.getPtId()).list();
//            }
//            list_pretask.forEach(pretask -> {
//                //查询他的所有任务是否都已完成
//                Long count_not_finish_task = taskService.lambdaQuery() //未完成的数量
//                        .eq(Task::getPtId, pretask.getId())
//                        .apply("producedCount != taskCount")
//                        .count();
//                System.out.println("count_not_finish_task::"+count_not_finish_task);
//                if (count_not_finish_task == 0) { //说明全部完成了
//                    //更新pretask的状态
//                    pretaskService.lambdaUpdate().set(Pretask::getExecuteState, OrderExecuteState.executed).eq(Pretask::getId, pretask.getId()).update();
//                }
//                //2.更新pretask上的已生产的数量
//
//            });
//        }

//        //2.更新pretask上的已生产的数量
        if (task.isProduct()){
//            List<Pretask> list_pretask;
            if (task.getPtmId() != null) {
                list_pretask = pretaskService.lambdaQuery().eq(Pretask::getPtmId, task.getPtmId()).list();
            } else {
                list_pretask = pretaskService.lambdaQuery().eq(Pretask::getId, task.getPtId()).list();
            }

            //更新pretask上的生产数量
            list_pretask.forEach(pretask -> {
                //更新生产数量
            LambdaUpdateWrapper<Pretask> wrapper = new LambdaUpdateWrapper<Pretask>().eq(Pretask::getId, pretask.getId());
                wrapper.set(Pretask::getProducedCount,count_task_submit);//设置数量
                if (task.getStatus() == TaskStatus.finish){
                    wrapper.set(Pretask::getExecuteState, OrderExecuteState.executed); //更新状态
                }
                pretaskService.update( wrapper);
//                pretaskService.lambdaUpdate().set(Pretask::getProducedCount,count_task_submit).eq(Pretask::getId, pretask.getId()).update();
            });
        }

        //3.更新销售详单上的状态
        if (!StrUtil.isEmptyIfStr(task.getOrderItemSaleIds())) {
            List<Long> list_orderItemSale_ids = Arrays.stream(task.getOrderItemSaleIds().split(",")).map(Long::valueOf).toList();
            //需要判断当前提交的任务货品是否和销售订单上的任务货品一致
            List<OrderItemSale> list_sale_items = orderItemSaleService.lambdaQuery().in(OrderItemSale::getId, list_orderItemSale_ids).list();
            List<OrderItemSale> list_sale_items_curr_goods= list_sale_items.stream().filter(item -> Long.valueOf(item.getGoodsId()).equals(task.getGoodsId())).toList();
            if (!list_sale_items_curr_goods.isEmpty()){ //如果是当前货品--才进行设置
                List<Long> list_curr_goods_itemIds = list_sale_items_curr_goods.stream().map(OrderItemSale::getId).toList();
                if (count_task_submit.compareTo(task.getTaskCount()) >= 0) {//任务未完成
                    orderItemSaleService.lambdaUpdate().set(OrderItemSale::getProcessState,OrderSaleState.PROCESS_ALL_REPORT).in(OrderItemSale::getId,list_curr_goods_itemIds).update();
                }else{
                    orderItemSaleService.lambdaUpdate().set(OrderItemSale::getProcessState,OrderSaleState.PROCESS_PART_REPORT).in(OrderItemSale::getId,list_curr_goods_itemIds).update();
                }
            }

        }

        return Result.success();

    }

    private List<TaskDetail> getTaskRecords(long tid) {
        List<TaskDetail> list = taskDetailService.lambdaQuery()
                .eq(TaskDetail::getTid, tid)
                .orderByDesc(TaskDetail::getId)
                .list();
        return list;
    }
}


























