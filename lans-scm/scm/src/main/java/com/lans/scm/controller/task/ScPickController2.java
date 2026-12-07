package com.lans.scm.controller.task;

import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.TaskSerialOutType;
import com.lans.scm.json.TaskPickPojo;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import com.lans.scm.util.ResultCode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("scpick2")
public class ScPickController2 {
    @Autowired
    TaskService taskService;
    @Autowired
    TaskLlService taskLlService;
    @Autowired
    TaskLlItemService taskLlItemService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    DeptService deptService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    TaskLlCkService taskLlCkService;
    @Autowired
    TaskLlCkItemService taskLlCkItemService;
    @Autowired
    TaskScRkService taskScRkService;
    @Autowired
    TaskSerialProductService taskSerialProductService;
    @Autowired
    InventoryFlowService inventoryFlowService;
    @Autowired
    InventoryZyService inventoryZyService;

    /**
     * 允许多个一起领料
     */
    @GetMapping("getPickItemsByTaskIds")
    public Result getPickItemsByTaskIds(String taskIds) {
        TaskPickPojo pojo = new TaskPickPojo();
        ArrayList<TaskLlItem> list_ll_items = new ArrayList<>();
        //todo 任务的话---只能一个任务一个任务的进行领料----多个一起领--有什么问题
        List<Task> list_tasks = taskService.lambdaQuery().inSql(Task::getId, taskIds).list();


//        Task task = list_tasks.get(0);
        for (Task task : list_tasks) {
            //1.计算task未领料的齐套量
            BigDecimal count_not_picked = task.getTaskCount().subtract(task.getPickedCount());
            task.setPlainLlCount(count_not_picked); //这个pc端是可以自定义的---但是不能超过未领料的齐套量
            task.setNotPickCount(count_not_picked);
            //2.获取他的领料bom
            List<TaskLlItem> list_llitems = taskLlItemService.lambdaQuery().eq(TaskLlItem::getTid, task.getId()).list();
            calLlItemInfo(list_llitems, count_not_picked);

            task.setList_ll_items(list_llitems); //这里也携带上---以便后续计算使用
            list_ll_items.addAll(list_llitems);
        }

        pojo.setList_tasks(list_tasks);
        pojo.setList_taskLlItems(list_ll_items);
        return Result.success(pojo);
    }



    @PostMapping("getPickItemsByTasks")
    public Result getPickItemsByTasks(@RequestBody List<Task> list_tasks) {
        //todo 任务的话---只能一个任务一个任务的进行领料----要是多个任务一起的话,有什么问题
        ArrayList<TaskLlItem> list_result = new ArrayList<>();

        for (Task task : list_tasks) {
            BigDecimal count_plain_ll = task.getPlainLlCount();
            List<TaskLlItem> list_ll_items = task.getList_ll_items();
            calLlItemInfo(list_ll_items, count_plain_ll);
            list_result.addAll(list_ll_items);
        }
//        Task task = list_tasks.get(0);

//        return Result.success(list_ll_items);
        return Result.success(list_result);

    }

    @PostMapping("getPickItemsByTasks2")
    public Result getPickItemsByTasks2(@RequestBody List<Task> list_tasks) {
        //todo 任务的话---只能一个任务一个任务的进行领料----要是多个任务一起的话,有什么问题
        TaskPickPojo pojo = new TaskPickPojo();
        ArrayList<TaskLlItem> list_ll_item_all = new ArrayList<>();

        for (Task task : list_tasks) {
            BigDecimal count_plain_ll = task.getPlainLlCount();
            List<TaskLlItem> list_llitems = task.getList_ll_items();
            calLlItemInfo(list_llitems, count_plain_ll);
            task.setList_ll_items(list_llitems);//这里也携带上---以便后续计算使用
            list_ll_item_all.addAll(list_llitems);
        }
        pojo.setList_tasks(list_tasks);
        pojo.setList_taskLlItems(list_ll_item_all);
        return Result.success(pojo);

    }

    /**
     * 多任务一起出库
     */
    @PostMapping("pickOutStockByTasks")
    @Transactional(rollbackFor = Exception.class)
    public Result pickOutStockByTasks(@RequestBody List<Task> list) throws Exception {

        for (Task task : list) {
            Result result = pickOutStockByTask(task);
            if (result.getCode() == ResultCode.ERROR.getCode()){
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return result;
            }
        }

        return Result.success();

    }

    /**
     * 进行领料出库
     */
//    @PostMapping("pickOutStockByTask")
    @Transactional(rollbackFor = Exception.class)
    public Result pickOutStockByTask(@RequestBody Task task) {

        //先判断是否完成领料了---防止重复领取---本地查询
        Task task_local = taskService.getById(task.getId());

        String orderSaleIds = task.getOrderSaleIds();
        String orderItemSaleIds = task.getOrderItemSaleIds();


        //所有已领取的量
        BigDecimal count_pickout_total = task_local.getPickedCount().add(task.getPlainLlCount());
        if (count_pickout_total.compareTo(task_local.getTaskCount()) > 0){
            return Result.error(task_local.getGoodsName()+": 已领齐套数量超出任务数量");
        }


//        Dept dept_jgzx = deptService.getByType(DeptType.ProcessingCenter, LansTools.getEnterPriseId()).get(0);
        List<Integer> list_dept_ids = deptService.getDeptIdsByTypes(LansTools.getEnterPriseId(), DeptType.ProcessingCenter, DeptType.PSZX);
        //0.构建领料出库单
        String ymdhms = DateUtils.get_hms();
        TaskLlCk order = new TaskLlCk();
        order.setCode("LLCKD" + ymdhms + task.getId());
        order.setTid(task.getId());
        BigDecimal taskPlainLlCount = task.getPlainLlCount(); //需要领料出库的任务量
        order.setMatchCount(taskPlainLlCount);//设置齐套量
        //设置关联属性
        order.setOrderSaleIds(orderSaleIds);
        order.setOrderItemSaleIds(orderItemSaleIds);
        order.setPtId(task.getPtId());
        order.setPtmId(task.getPtmId());

        //保存领料出库单
        taskLlCkService.save(order);
        List<TaskLlItem> list_ll_items = task.getList_ll_items();
        //生成详单
        for (TaskLlItem llItem : list_ll_items) {

            TaskLlCkItem item = new TaskLlCkItem();
            item.setOrderId(order.getId());//设置父id
            //生成详单
            item.setGoodsId(llItem.getGoodsId());
            item.setGoodsName(llItem.getGoodsName());
            item.setGoodsSpec(llItem.getSpec());
            item.setGoodsUnit(llItem.getUnit());

            //设置关联关系
            item.setLlitemId(llItem.getId());
            item.setPtId(llItem.getPtId());
            item.setPtmId(llItem.getPtmId());
            item.setTid(llItem.getTid());


            if (llItem.isHasNodes()){ //部件
                //1.序列号绑定设置
                if (llItem.isSn() ){
                    //序列产品的id
                    List<Long> list_serial_product_ids = llItem.getList_serial_product_ids();
                    if (list_serial_product_ids != null && !list_serial_product_ids.isEmpty()){
                        //将可用设置为不可用
                        taskSerialProductService.updateOutTypes(list_serial_product_ids,TaskSerialOutType.OUT_TYPE_PICK);


                        //序列号绑定
                        String serialCodes = list_serial_product_ids.stream().map(id -> "" + id).collect(Collectors.joining(","));
                        item.setSerialCodeIds(serialCodes);
                        //2.批次上数量更新
                        //taskScRkService----相当于批次了---这里不用批次管理
//                        List<TaskSerialProduct> list_serial_products = taskSerialProductService.lambdaQuery().in(TaskSerialProduct::getId, list_serial_product_ids).list();
//                        //批次计算
//                        Map<Long, List<TaskSerialProduct>> map_rkId_list = list_serial_products.stream().collect(Collectors.groupingBy(TaskSerialProduct::getTaskRkId));
//                        map_rkId_list.forEach((rkId, list_serical_products) -> {
//                            //更新批次上可用数量
//                            taskScRkService.lambdaUpdate()
//                                    .setSql("canuseCount = canuseCount - " + list_serical_products.size()) // 直接拼接 SQL 表达式
//                                    .eq(TaskScRk::getId, rkId)
//                                    .update();
//                        });
                    }
                }else{//不是序列,但是还是部件----那么批次上的可用量也是需要进行更新的----没有批次了---pc端领料时候,没有选批次--那么这里就确定不了,所以先不考虑批次了


                }

            }


            //需要从仓库出的领用量扣减与出库量增加
            //1.
//            BigDecimal count_total_ck = llItem.getInventoryPickOutCount().add(llItem.getSubmitPickOutCount());
//            BigDecimal count_ll_finished = llItem.getFinishLlCount().add(count_total_ck);//所有已完成领料量
            BigDecimal count_ll_need_out_remain = new BigDecimal("0");//还需要出库的数量
            BigDecimal count_ll_finished = new BigDecimal("0");//所有完成出库的数量
            if (llItem.isHasNodes()){
                //还需要从仓库中出的
                 count_ll_need_out_remain = llItem.getNeedInvOutCount().subtract(llItem.getInventoryPickOutCount());//剩余占用量
                //总的完成量  = 已完成的 + 从仓库出的  + 从报工中出的
                count_ll_finished = llItem.getFinishLlCount().add(llItem.getInventoryPickOutCount()).add(llItem.getSubmitPickOutCount());
            }else{//物料
                 count_ll_need_out_remain = llItem.getNeedInvOutCount().subtract(llItem.getInventoryPickOutCount());//剩余占用量
                 //物料---只有从仓库中出
                count_ll_finished = llItem.getFinishLlCount().add(llItem.getInventoryPickOutCount());
            }
            //更新领料详单
            taskLlItemService.lambdaUpdate() //中间部件---但是有领用
                    .set(TaskLlItem::getNeedInvOutCount, count_ll_need_out_remain)
                    .set(TaskLlItem::getFinishLlCount, count_ll_finished)
                    .eq(TaskLlItem::getId, llItem.getId()).update();

            //报工的可用量--进行扣减---这里允许负库存
            if (llItem.isHasNodes()) {//部件
                //报工使用量
                BigDecimal submitPickOutCount = llItem.getSubmitPickOutCount();  //计划倒冲量
                //报工可用量是要进行扣减的----从工单中进行扣减
                Task task_self = taskService.queryTaskByGoodsIdAndPtmOrPtId(task.getPtmId(), task.getPtId(), llItem.getGoodsId());
                if (task_self != null) {
                    BigDecimal count_task_canuse_remain = task_self.getCanuseCount().subtract(submitPickOutCount);
//                    if (count_task_canuse_remain.compareTo(new BigDecimal("0")) < 0){
//                        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
//                        return Result.error("领料出库单生成失败: "+llItem.getGoodsName()+"任务可用量不足");
//                    }
                    //3.更新任务上的可用量
                    taskService.lambdaUpdate()
                            .set(Task::getCanuseCount, count_task_canuse_remain)
                            .eq(Task::getId, task_self.getId())
                            .update();
                }
            }
            //仓库属性
            List<InventoryItems> list_inventory_items = inventoryItemsService.getByGoodsAndDeptIds(llItem.getGoodsId(), list_dept_ids);

            InventoryItems inventoryItem;
            if (!list_inventory_items.isEmpty()) {
                //如果是中间部件---那么就不能从这里进行扣减了
                item.setInventoryId(llItem.getInventoryId());
                item.setInventoryName(llItem.getInventoryName());
                item.setInventoryItemId(llItem.getInventoryItemId());
                //出库数量----就是仓库的出库量

//                item.setCount(count_total_ck);//领料出库单中---出的是所有的数量--仓库中出的是只有领用的
                item.setCount(llItem.getInventoryPickOutCount().add(llItem.getSubmitPickOutCount()));//领料出库单中---出的是所有的数量--仓库中出的是只有领用的
                //更新仓库中数量
                //如果是中间部件-----那么pickoutCount是0----仓库不会更新的--只有部件上有领用量才会进入到这里
                 inventoryItem = list_inventory_items.get(0);
                BigDecimal count_inventory_remain = new BigDecimal(inventoryItem.getCount()).subtract(llItem.getInventoryPickOutCount());

                //如果库存不够---那么不允许
                if (count_inventory_remain.compareTo(BigDecimal.ZERO) < 0){
                    //可以进到这里--物料等应当都是够的-------在mrp时候就满足所有了
                    TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                    return Result.error(llItem.getGoodsName()+": 库存不足");
                }


                inventoryItemsService.lambdaUpdate()
                        .set(InventoryItems::getCount, count_inventory_remain)
                        .eq(InventoryItems::getId, inventoryItem.getId()).update();
            }else{
                //没有仓库--应当报错
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return Result.error(llItem.getGoodsName()+": 没有找到仓库");
            }
            //保存领料出库详单
            taskLlCkItemService.save(item);


            //库存占用量进行扣减
            inventoryZyService.subZyCountByTaskLlOutInv(llItem);
//            if (llItem.getInventoryPickOutCount().compareTo(BigDecimal.ZERO) > 0){  //排除报工扣减的
//            List<InventoryZy> list_zy_self;
//                if (!StrUtil.isEmptyIfStr(llItem.getPtmId())){
//                    list_zy_self = inventoryZyService.lambdaQuery().eq(InventoryZy::getGoodsId, llItem.getGoodsId())
//                            .apply("find_in_set({0},ptmIds) > 0", llItem.getPtmId()).list();
//                }else {
//                    list_zy_self = inventoryZyService.lambdaQuery().eq(InventoryZy::getGoodsId, llItem.getGoodsId())
//                            .apply("find_in_set({0},ptIds) > 0", llItem.getPtId()).list();
//                }
//                BigDecimal curr_inv_out_count = llItem.getInventoryPickOutCount();
//                for (InventoryZy item_zy : list_zy_self) {
//                    if (curr_inv_out_count.compareTo(BigDecimal.ZERO) > 0){
//                        if (item_zy.getCount().compareTo(curr_inv_out_count) > 0){//占用量大于当前的出库量
//                            BigDecimal count_zy_remain = item_zy.getCount().subtract(curr_inv_out_count);
//                            inventoryZyService.lambdaUpdate()
//                                    .set(InventoryZy::getCount, count_zy_remain)//更新占用量
//                                    .eq(InventoryZy::getId, item_zy.getId())
//                                    .update();
//                            curr_inv_out_count = BigDecimal.ZERO;
//
//                        }else{
//                            curr_inv_out_count = curr_inv_out_count.subtract(item_zy.getCount());
//                            inventoryZyService.removeById(item_zy.getId()); //移除掉当前的占用量
//                        }
//                    }
//
//                }
//            }

            //增加库存流水记录
            inventoryFlowService.saveByTaskLlCkItem(task_local,item,inventoryItem);

        }

        //3.更新工单上的领料数量
        BigDecimal count_picedkout = task.getPickedCount().add(taskPlainLlCount);
        taskService.lambdaUpdate()
                .set(Task::getPickedCount, count_picedkout)
                .eq(Task::getId, task.getId()).update();



        return Result.success();
    }

    private void calLlItemInfo(List<TaskLlItem> list_llitems, BigDecimal plain_ll_count) {
        List<Integer> list_dept_ids = deptService.getDeptIdsByTypes(LansTools.getEnterPriseId(), DeptType.PSZX, DeptType.ProcessingCenter);

        for (TaskLlItem llItem : list_llitems) {
            BigDecimal count_require = llItem.getPickRatio().multiply(plain_ll_count);
            llItem.setRequireCount(count_require);
            if (llItem.isHasNodes()) {//如果是部件
                //1.查找此任务的工单
                Task task_self = taskService.queryTaskByGoodsIdAndPtmOrPtId(llItem.getPtmId(), llItem.getPtId(), llItem.getGoodsId());
                //2.报工可用量
                BigDecimal   count_submit_canuse = BigDecimal.ZERO;
                if (task_self != null) {
                    count_submit_canuse = task_self.getCanuseCount();
//                    llItem.setSubmitCanUseCount(task_self.getCanuseCount());//3.报工可用量
//                    System.out.println(task_self.getCanuseCount().toPlainString());
                }

                //3.需要从仓库出的---优先从仓库中出
                //a.可以从仓库中出的数量还有多少
                BigDecimal count_can_invout_temp = llItem.getNeedInvOutCount().subtract(llItem.getFinishLlCount());
                if (count_can_invout_temp.compareTo(BigDecimal.ZERO) > 0 ){
                    //b.仓库中出的数量大于需求量---优先仓库中出
                    if (count_can_invout_temp.compareTo(count_require) > 0){
                        //c.仓库中可出数量大于需求量---那么仓库中出的数量就是需求量
                        llItem.setInventoryPickOutCount(count_require);
                        //d.从报工中出的就是0
                        llItem.setSubmitPickOutCount(BigDecimal.ZERO);
                    }else{//e.仓库中可出的数量小于需求量---需要仓库和报工中出
                        llItem.setInventoryPickOutCount(count_can_invout_temp);//仓库可出的都出了---剩下的从报工中出
                        //f.需要从报工中出的
                        BigDecimal count_need_submit = count_require.subtract(count_can_invout_temp);
                        llItem.setSubmitPickOutCount(count_need_submit);
                    }
                }else{//g.仓库中没有可出的----那么只能从报工中出
                    llItem.setInventoryPickOutCount(BigDecimal.ZERO);
                    llItem.setSubmitPickOutCount(count_require);
                }
                //4.需要从报工中出的







                llItem.setInventoryPickOutCount(llItem.getNeedInvOutCount()); //1.从仓库中出的数量
                //需要从报工领取量------需求量减去领用的就(从仓库中出的)---剩下的就是需要从报工中领取中
                //1.需要从仓库出的
                //2.需要从报工中出的




                BigDecimal count_submit = count_require.subtract(llItem.getNeedInvOutCount());
                llItem.setSubmitPickOutCount(count_submit); //2.需要从报工中出的数量---计划倒冲量


                if (llItem.getGoodsName().contains("数码屏仪表总成")){
                    System.out.println("名称:"+llItem.getGoodsName());
                    System.out.println("ratio::"+llItem.getPickRatio()+";数量:"+plain_ll_count.toPlainString());
                    System.out.println("require::"+count_require.toPlainString());
                    System.out.println("needInvOut::"+llItem.getNeedInvOutCount().toPlainString());
                    System.out.println("submit:"+count_submit.toPlainString());
                }
            } else {
                llItem.setInventoryPickOutCount(count_require);//物料的出库量---需要从仓库中出的数量

            }
            //需要计算仓库和仓库数量

            List<InventoryItems> list_inventory_items = inventoryItemsService.getByGoodsAndDeptIds(llItem.getGoodsId(), list_dept_ids);
            if (!list_inventory_items.isEmpty()) {
                InventoryItems inventoryItem = list_inventory_items.get(0);
                BigDecimal count_inventory = new BigDecimal(inventoryItem.getCount());

                //获取到仓库
                Inventory inventory = inventoryService.getById(inventoryItem.getInventoryId());
                llItem.setInventoryCount(count_inventory);
                llItem.setInventoryItemId(inventoryItem.getId());
                llItem.setInventoryId(inventoryItem.getInventoryId());
                llItem.setInventoryName(inventory.getInventoryName());



                //需要去掉库存占用量---
                //减去自己的
//                List<InventoryZy> list_zy_all = inventoryZyService.lambdaQuery().eq(InventoryZy::getGoodsId, llItem.getGoodsId()).list();
//                ArrayList<InventoryZy> list_zy_others = new ArrayList<>();
//                for (InventoryZy item : list_zy_all) {
//                    if (!StrUtil.isEmptyIfStr(llItem.getPtmId())){
//                        if (!item.getPtmIds().contains(llItem.getPtmId()+"")){
//                            list_zy_others.add(item);
//                        }
//                    }else{
//                        if (!item.getPtIds().contains(llItem.getPtId()+"")){
//                            list_zy_others.add(item);
//                        }
//                    }
//                }
//
//                //总的有效占用量
//                BigDecimal count_zy_all = list_zy_others.stream().map(item -> item.getCount()).reduce(BigDecimal.ZERO, BigDecimal::add);
//

                BigDecimal count_zy_sub_self = inventoryZyService.getZyCountSubSelfByTaskLlItem(llItem);

                //库存可用量
                BigDecimal count_inventory_available = count_inventory.subtract(count_zy_sub_self);
                llItem.setInventoryCount_available(count_inventory_available);//设置库存可用量
            }
        }
    }
    @GetMapping("getCanUseSerialProductByGoodsId")
    public Result getCanUseSerialProductByGoodsId(Long goodsId) {
        //1.将所有可用的序列--都列出来
        List<TaskSerialProduct> list_canuse = taskSerialProductService.lambdaQuery().eq(TaskSerialProduct::getGoodsId, goodsId)
                .eq(TaskSerialProduct::isCanuse, true)
                .list();
        return Result.success(list_canuse);
    }

}

















