package com.lans.scm.controller.task;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderSaleState;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("scrk")
public class TaskScRkController {
    @Autowired
    TaskService taskService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    TaskScRkService taskScRkService;
    @Autowired
    TaskSerialProductService taskSerialProductService;
    @Autowired
    private TaskLlCkItemService taskLlCkItemService;
    @Autowired
    InventoryFlowService inventoryFlowService;
    @Autowired
    DeptService deptService;
    @Autowired
    OrderItemSaleService orderItemSaleService;
    @Autowired
    private PretaskService pretaskService;
    @Autowired
    InventoryZyService inventoryZyService;
    @Autowired
    private PretaskmainService pretaskmainService;




    @GetMapping("/list")
    public Result list(@DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startTime,
                                            @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endTime,
                                            int currentPage, int pageSize) {
        //1.从task中查询ptId和ptmId---分组查看
        int enterPriseId = LansTools.getEnterPriseId();

        LambdaQueryWrapper<TaskScRk> queryWrapper = new LambdaQueryWrapper<TaskScRk>()
                .eq(TaskScRk::getEnterpriseId, enterPriseId)
                .orderByDesc(TaskScRk::getCreateTime);
         if (startTime != null){
             queryWrapper.between(TaskScRk::getCreateTime, startTime, endTime);
         }
        Page<TaskScRk> page = taskScRkService.page(new Page<TaskScRk>(currentPage, pageSize));

        for (TaskScRk taskScRk : page.getRecords()) {
            Task task = taskService.getById(taskScRk.getTaskId());
            taskScRk.setTaskCode(task.getCode());
        }
        return  Result.success(page);
    }




    @GetMapping("getSerialCodeByRkId")
    public Result getSerialCodeByRkId(Long rkId){
        List<TaskSerialProduct> list = taskSerialProductService.lambdaQuery().eq(TaskSerialProduct::getTaskRkId, rkId).list();
        return Result.success(list);
    }

    @GetMapping("getSerialCodeByTid")
    public Result getSerialCodeByTid(Long tid){
        List<TaskSerialProduct> list = taskSerialProductService.lambdaQuery().eq(TaskSerialProduct::getTaskId, tid).list();
        return Result.success(list);
    }















    @GetMapping("listByTaskIds")
    public Result listByTaskIds(String taskIds) {

        List<Task> list = taskService.lambdaQuery().inSql(Task::getId, taskIds).list();
        List<Integer> list_dept_ids = deptService.getDeptIdsByTypes(LansTools.getEnterPriseId(), DeptType.PSZX, DeptType.ProcessingCenter);
        for (Task task : list) {
            //是最终任务---有需要入库的数量
            if (task.getTotalNeedInboundCount().compareTo(BigDecimal.ZERO) > 0) {
                //1.需要入库的数量  = 总的需要入库的数量 - 已经入库的数量
                BigDecimal count_need_inbound = task.getTotalNeedInboundCount().subtract(task.getInboundCount());
                //2.已生产的可用的数量大于需要入库的数量---
                if (task.getCanuseCount().compareTo(count_need_inbound) >= 0) {//可用数量大于需要入库的数量----可入库数量就是:需要入库的数量
                    task.setCanInboundCount(count_need_inbound);
                    task.setCurrInboundCount(count_need_inbound);
                } else {//可用数量 小于 需要入库的数量------需要入库的数量就是可用量
                    task.setCanInboundCount(task.getCanuseCount());
                    task.setCurrInboundCount(task.getCanuseCount());//当前确定要入库的数量
                }
                //3.获取仓库---不能获取门店仓库中的
                List<Inventory> list_inventories = inventoryService.listByGoodsAndDeptIds(task.getGoodsId(), list_dept_ids);
                if (!list_inventories.isEmpty()) {
                    Inventory inventory = list_inventories.get(0);
                    task.setInventoryId(inventory.getId());
                    task.setInventoryName(inventory.getInventoryName());
                }
            }
        }
        return Result.success(list);
    }

    @GetMapping("getCanUseSerialCode")
    public Result getCanUseSerialCode(long goodsId, long tid) {
        Task task = taskService.getById(tid);
        //为入库查询已经领料的序列号---已经领过的序列号就不能再用了
        List<String> list_finished_ruku_serialCodes = taskSerialProductService.lambdaQuery()
                .eq(TaskSerialProduct::getTaskId, tid)
                .eq(TaskSerialProduct::getGoodsId, goodsId)
                .isNotNull(TaskSerialProduct::getSerialCode)
                .list()
                .stream()
                .map(TaskSerialProduct::getSerialCode).toList();


        List<TaskLlCkItem> list = new ArrayList<>();
        //1.获取所有涉及到的不是他的领料出库详单
        if (task.getPtmId() != null) {
            list = taskLlCkItemService.lambdaQuery()
                    .eq(TaskLlCkItem::getPtmId, task.getPtmId())
                    .ne(TaskLlCkItem::getGoodsId, goodsId)
                    .isNotNull(TaskLlCkItem::getSerialCodeIds)
                    .list();
        } else if (task.getPtId() != null) {
            list = taskLlCkItemService.lambdaQuery()
                    .eq(TaskLlCkItem::getPtId, task.getPtId())
                    .ne(TaskLlCkItem::getGoodsId, goodsId)
                    .isNotNull(TaskLlCkItem::getSerialCodeIds)
                    .list();

        }
        //2.将领料详单中的序列号对应的序列产品id转换出来
        List<Long> list_serail_ids = list.stream()
                .flatMap(item -> Arrays.stream(item.getSerialCodeIds().split(",")))
                .map(Long::parseLong)
                .toList();
        //依据序列产品的id找出对应的序列号
        if (!list_serail_ids.isEmpty()) {
            List<String> list_serail_codes = taskSerialProductService.lambdaQuery()
                    .select(TaskSerialProduct::getSerialCode)
                    .in(TaskSerialProduct::getId, list_serail_ids)
                    .list()
                    .stream()
                    .distinct()//需要去重
                    .map(TaskSerialProduct::getSerialCode)
                    .filter(serialcode -> !list_finished_ruku_serialCodes.contains(serialcode))//需要不包含才可以
                    .toList();
            return Result.success(list_serail_codes);
        } else {
            return Result.success(List.of());
        }

    }

    @PostMapping("addRkOrders")
    @Transactional(rollbackFor = Exception.class)
    public Result addRkOrders(@RequestBody List<Task> list_tasks) {
        String hms = DateUtils.get_hms();
        int enterPriseId = LansTools.getEnterPriseId();
        List<Integer> list_dept_ids = deptService.getDeptIdsByTypes(enterPriseId, DeptType.PSZX, DeptType.ProcessingCenter);
        for (Task task : list_tasks) {
            //1.任务的入库量
            BigDecimal count_total_inbound = task.getCurrInboundCount().add(task.getInboundCount());
            //2.任务的可用数量----这里是需要减去的-----可用量指的是:去掉报工领用的---去掉入了库的
            BigDecimal count_canuse_remain = task.getCanuseCount().subtract(task.getCurrInboundCount());
            //2.更新任务---入库数量---可用数量
            taskService.lambdaUpdate()
                    .set(Task::getInboundCount, count_total_inbound)
                    .set(Task::getCanuseCount, count_canuse_remain)
                    .eq(Task::getId, task.getId()).update();


            String orderSaleIds = task.getOrderSaleIds();
            String orderItemSaleIds = task.getOrderItemSaleIds();

            //3.创建入库单
            String code = "SCRK-" + hms + task.getId();
            TaskScRk order = new TaskScRk();
            order.setGoodsId(task.getGoodsId());
            order.setGoodsName(task.getGoodsName());
            order.setGoodsUnit(task.getUnit());
            order.setGoodsSpec(task.getSpec());
            order.setCode(code);
            order.setCount(task.getCurrInboundCount());
            order.setSn(task.isSn());
            order.setCanuseCount(task.getCurrInboundCount());
            order.setEnterpriseId(enterPriseId);
            order.setInventoryId(task.getInventoryId());
            order.setInventoryName(task.getInventoryName());
            //关联关系
            order.setPtmId(task.getPtmId());
            order.setPtId(task.getPtId());
            order.setTaskId(task.getId());
            order.setOrderSaleIds(orderSaleIds);
            order.setOrderItemSaleIds(orderItemSaleIds);
            taskScRkService.save(order);
            //4.序列号写入
            if (task.isSn()) {//序列产品
                List<TaskSerialProduct> list_serial_codes = task.getList_serialcodes();
                for (TaskSerialProduct bean : list_serial_codes) { //序列号创建
                    bean.setGoodsId(task.getGoodsId());
                    bean.setGoodsName(task.getGoodsName());


                    //需要校验code是否合法-----现在生成的序列号(必须是唯一的,现在是唯一的,未来也需要时唯一的
                    //仪表总成在仓库中有1,2,3....10    //成品领用了仪表总成是:1,2---那么成品后续的序列号不能是3,4,5,6---否则以后领用仪表总成做成品那么就重复的---同一个货品会出现多个一样的序列号
                    if (!bean.isYudingCode()) {
                        //不是预定code的需要校验---要求数据库中没有此序列号才可以
                        Long count_having = taskSerialProductService.lambdaQuery()
                                .eq(TaskSerialProduct::getEnterpriseId, LansTools.getEnterPriseId())
                                .eq(TaskSerialProduct::getGoodsId, task.getGoodsId()) //货品id
                                .eq(TaskSerialProduct::getSerialCode, bean.getSerialCode()).count();
                        if (count_having > 0) {
                            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                            return Result.error(bean.getSerialCode() + "序列号已存在,请更改");
                        }
                    }
                    bean.setEnterpriseId(enterPriseId);
                    bean.setInventoryId(task.getInventoryId());
                    bean.setInventoryName(task.getInventoryName());
                    //关联关系
                    bean.setRkCode(code);
                    bean.setPtId(task.getPtId());
                    bean.setPtmId(task.getPtmId());
                    bean.setTaskId(task.getId());
                    bean.setTaskRkId(order.getId());
                    bean.setOrderSaleIds(orderSaleIds);
                    bean.setOrderItemSaleIds(orderItemSaleIds);
                }
                taskSerialProductService.saveBatch(list_serial_codes);

            }

            InventoryZy item_zy = null;
            //占用量进行转换
            if (!StrUtil.isEmptyIfStr(task.getPtmId())) {
                List<Pretask> list_ptm_zy_pretasks = pretaskService.lambdaQuery().
                        eq(Pretask::getPtmId, task.getPtmId())
                        //此处的前提是---只要有占用的---一定是销售mrp计算--转过来的--否则pretask上的zyCount不可能有值
                        .eq(Pretask::getGoodsId, task.getGoodsId())
                        .isNotNull(Pretask::getOrderItemSaleIds)
                        .apply("zyCount > 0")
                        .list();

                //此处的前提是---只要有占用的---一定是销售mrp计算--转过来的--否则pretask上的zyCount不可能有值
                BigDecimal count_zy_total = list_ptm_zy_pretasks.stream().map(Pretask::getZyCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
                if (count_zy_total.compareTo(BigDecimal.ZERO) > 0) {

                    BigDecimal count_zy_convert = new BigDecimal("0.0"); //有多少数量转为库存占用量
                    if (count_zy_total.compareTo(task.getCurrInboundCount()) > 0) {
                        count_zy_convert = task.getCurrInboundCount();//总的占用量大于当前的入库量---那么当前的入库量全部转为库存占用量
                    } else {//总的占用量小于当前的入库量---那么总的占用量全部转为库存占用量
                        count_zy_convert = count_zy_total;
                    }
                     item_zy = new InventoryZy();
                    item_zy.setGoodsId(Math.toIntExact(task.getGoodsId()));
                    item_zy.setEnterpriseId(enterPriseId);
                    item_zy.setSaleItemIds(orderItemSaleIds);//关联到销售中去
                    item_zy.setCount(count_zy_convert);
                    //然后进行保存
                    inventoryZyService.save(item_zy);

                    //pretask上占用量进行扣减
                    BigDecimal count_zy_convert_remian = count_zy_convert;
                    for (Pretask pretask : list_ptm_zy_pretasks) {
                        if (count_zy_convert_remian.compareTo(BigDecimal.ZERO) > 0) {
                            if (count_zy_convert_remian.compareTo(pretask.getZyCount()) > 0) {
                                //转换的量大于pretask的占用量---那么转换的量全部扣减 pretask的占用量
                                pretask.setZyCount(BigDecimal.ZERO);
                                pretaskService.lambdaUpdate()
                                        .set(Pretask::getZyCount, BigDecimal.ZERO)
                                        .eq(Pretask::getId, pretask.getId()).update();
                                count_zy_convert_remian = count_zy_convert_remian.subtract(pretask.getZyCount());
                            }else{
                                pretaskService.lambdaUpdate()
                                        .set(Pretask::getZyCount, count_zy_convert_remian)
                                        .eq(Pretask::getId, pretask.getId()).update();
                                count_zy_convert_remian = BigDecimal.ZERO;
                            }
                        }
                    }

                }

            } else {
                //此处的前提是---只要有占用的---一定是销售mrp计算--转过来的--否则pretask上的zyCount不可能有值
                Pretask pretask = pretaskService.getById(task.getPtId());
                if (pretask.getZyCount().compareTo(BigDecimal.ZERO) > 0) {
                     item_zy = new InventoryZy();
                    item_zy.setGoodsId(Math.toIntExact(pretask.getGoodsId()));
                    item_zy.setCount(task.getCurrInboundCount()); //只要入库的---都是占用的---因为是ptId
                    item_zy.setEnterpriseId(enterPriseId);
                    item_zy.setSaleItemIds(orderItemSaleIds);//关联到销售中去
                    //然后进行保存
                    inventoryZyService.save(item_zy);
                    //pretask中的占用量进行扣减
                    BigDecimal count_zy_remain = pretask.getZyCount().subtract(task.getCurrInboundCount());
                    pretaskService.lambdaUpdate().set(Pretask::getZyCount, count_zy_remain).eq(Pretask::getId, pretask.getId()).update();
                    //如果是销售--销售详单上进行回写





                }
            }


            //5.仓库变动
            //1.查找本地local的库存---仓库变动
            List<InventoryItems> list_inventory_items_local = inventoryItemsService.getByGoodsAndDeptIds(Math.toIntExact(task.getGoodsId()), list_dept_ids);

            Inventory inventory_curr = inventoryService.getById(task.getInventoryId());
            if (!list_inventory_items_local.isEmpty()) {
                InventoryItems inventory_local = list_inventory_items_local.get(0);
                //1.先查看机构是否有变动
                //更新库存量
                BigDecimal count_inventory = new BigDecimal(inventory_local.getCount()).add(task.getCurrInboundCount());
                inventoryItemsService.lambdaUpdate()
                        .set(InventoryItems::getDeptId, inventory_curr.getDeptId())
                        .set(InventoryItems::getInventoryId, inventory_curr.getId())
                        .set(InventoryItems::getCount, count_inventory.toString())
                        .eq(InventoryItems::getId, inventory_local.getId()).update();
                //增加生产入库流水记录
                inventoryFlowService.saveByTaskScRkItem(task, order, inventory_local);
            } else { //没有的话,就新建
                InventoryItems inventory_items = new InventoryItems();
                inventory_items.setGoodsId(task.getGoodsId());
                inventory_items.setInventoryId(inventory_curr.getId());
                inventory_items.setDeptId(inventory_curr.getDeptId());
                inventory_items.setCount(task.getCurrInboundCount().toPlainString()); //设置数量
                inventory_items.setEnterpriseId(enterPriseId);
                //进行保存
                inventoryItemsService.save(inventory_items);
                //增加流水
                //之前的库存是0---因为是新增的--但是刚才保存库存时--给新增了
                inventory_items.setCount("0");
                inventoryFlowService.saveByTaskScRkItem(task, order, inventory_items);
            }

            //销售详单状态更新
            if (!StrUtil.isEmptyIfStr(task.getOrderItemSaleIds())) {
                List<Long> list_orderItemSale_ids = Arrays.stream(task.getOrderItemSaleIds().split(",")).map(Long::valueOf).toList();
                //需要判断当前提交的任务货品是否和销售订单上的任务货品一致
                List<OrderItemSale> list_sale_items = orderItemSaleService.lambdaQuery().in(OrderItemSale::getId, list_orderItemSale_ids).list();
                List<OrderItemSale> list_sale_items_curr_goods = list_sale_items.stream().filter(item -> Long.valueOf(item.getGoodsId()).equals(task.getGoodsId())).toList();
                //需要给销售详单回写绑定占用id
                if (!list_sale_items_curr_goods.isEmpty()){
                    for (OrderItemSale itemSale : list_sale_items_curr_goods) {
                        //1.回绑占用id
                        if (item_zy != null){
                            if (!StrUtil.isEmptyIfStr(itemSale.getInventoryZyIds())){
                                String inventoryZyIds = itemSale.getInventoryZyIds()+","+item_zy.getId();
                                itemSale.setInventoryZyIds(inventoryZyIds);
                            }else{
                                itemSale.setInventoryZyIds(item_zy.getId().toString());
                            }
                        }
                        //2.更新状态
                        if (count_total_inbound.compareTo(task.getTaskCount()) >= 0) {//任务未完成
                            itemSale.setProcessState(OrderSaleState.PROCESS_ALL_IN_STORE);
                        } else {
                           itemSale.setProcessState(OrderSaleState.PROCESS_PARE_IN_STORE);
                        }
                    }
                    //进行更新
                    orderItemSaleService.updateBatchById(list_sale_items_curr_goods);
                }
//                if (!list_sale_items_curr_goods.isEmpty()) { //如果是当前货品--才进行设置
//                    List<Long> list_curr_goods_itemIds = list_sale_items_curr_goods.stream().map(OrderItemSale::getId).toList();
//                    if (count_total_inbound.compareTo(task.getTaskCount()) >= 0) {//任务未完成
//                        orderItemSaleService.lambdaUpdate().set(OrderItemSale::getProcessState, OrderSaleState.PROCESS_ALL_IN_STORE)
//                                .in(OrderItemSale::getId, list_curr_goods_itemIds).update();
//                    } else {
//                        orderItemSaleService.lambdaUpdate().set(OrderItemSale::getProcessState, OrderSaleState.PROCESS_PARE_IN_STORE)
//                                .in(OrderItemSale::getId, list_curr_goods_itemIds).update();
//                    }
//                }
            }


        }
        return Result.success();
    }
}






























