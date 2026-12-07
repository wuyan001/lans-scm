package com.lans.scm.controller.task;

import cn.hutool.core.util.StrUtil;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderSaleState;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("scrk2")
public class TaskScRkController2 {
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
                List<Inventory> list_inventories = inventoryService.listByGoodsAndDeptIds(task.getGoodsId(),list_dept_ids);
                if (!list_inventories.isEmpty()){
                    Inventory inventory = list_inventories.get(0);
                    task.setInventoryId(inventory.getId());
                    task.setInventoryName(inventory.getInventoryName());
                }
            }
        }
        return Result.success(list);
    }

    @GetMapping("getCanUseSerialCode")
    public Result getCanUseSerialCode(long goodsId,long tid){
        Task task = taskService.getById(tid);
        //为入库查询已经领料的序列号---已经领过的序列号就不能再用了
        List<String> list_finished_ruku_serialCodes = taskSerialProductService.lambdaQuery()
                .eq(TaskSerialProduct::getTaskId, tid)
                .eq(TaskSerialProduct::getGoodsId, goodsId)
                .isNotNull(TaskSerialProduct::getSerialCode)
                .list()
                .stream()
                .map(TaskSerialProduct::getSerialCode).toList();


        List<TaskLlCkItem> list  = new ArrayList<>();
        //1.获取所有涉及到的不是他的领料出库详单
        if (task.getPtmId() != null){
            list = taskLlCkItemService.lambdaQuery()
                    .eq(TaskLlCkItem::getPtmId, task.getPtmId())
                    .ne(TaskLlCkItem::getGoodsId, goodsId)
                    .isNotNull(TaskLlCkItem::getSerialCodeIds)
                    .list();
        }else if (task.getPtId() != null){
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
        if (!list_serail_ids.isEmpty()){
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
        }else{
            return  Result.success(List.of());
        }

    }
    @PostMapping("addRkOrders")
    @Transactional(rollbackFor = Exception.class)
    public Result addRkOrders(@RequestBody List<Task> list_tasks){
        String hms = DateUtils.get_hms();
        int enterPriseId = LansTools.getEnterPriseId();
        List<Integer> list_dept_ids = deptService.getDeptIdsByTypes(enterPriseId, DeptType.PSZX, DeptType.ProcessingCenter);
        for (Task task : list_tasks) {
            //1.任务的入库量
            BigDecimal count_total_inbound = task.getCurrInboundCount().add(task.getInboundCount());
//            if (count_total_inbound.compareTo(task.getTotalNeedInboundCount()) > 0){
//                return Result.error("入库数量不能大于总需要入库数量");
//            }
            //2.任务的可用数量----这里是需要减去的-----可用量指的是:去掉报工领用的---去掉入了库的
            BigDecimal count_canuse_remain = task.getCanuseCount().subtract(task.getCurrInboundCount());
            //2.更新任务---入库数量---可用数量
            taskService.lambdaUpdate()
                    .set(Task::getInboundCount,count_total_inbound)
                    .set(Task::getCanuseCount,count_canuse_remain)
                    .eq(Task::getId,task.getId()).update();


            String orderSaleIds = task.getOrderSaleIds();
            String orderItemSaleIds = task.getOrderItemSaleIds();

            //3.创建入库单
            String code = "SCRK-"+hms+task.getId();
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
            if (task.isSn()){//序列产品
                List<TaskSerialProduct> list_serial_codes = task.getList_serialcodes();
//                ArrayList<TaskSerialProduct> list_serial_product = new ArrayList<>();
                for (TaskSerialProduct bean : list_serial_codes) { //序列号创建
//                    TaskSerialProduct bean = new TaskSerialProduct();
                    bean.setGoodsId(task.getGoodsId());
                    bean.setGoodsName(task.getGoodsName());
//                    bean.setSerialCode(serialCode); // 本身已经有了


                    //需要校验code是否合法-----现在生成的序列号(必须是唯一的,现在是唯一的,未来也需要时唯一的
                    //仪表总成在仓库中有1,2,3....10    //成品领用了仪表总成是:1,2---那么成品后续的序列号不能是3,4,5,6---否则以后领用仪表总成做成品那么就重复的---同一个货品会出现多个一样的序列号
                    if (!bean.isYudingCode()){
                        //不是预定code的需要校验---要求数据库中没有此序列号才可以
                        Long count_having = taskSerialProductService.lambdaQuery()
                                .eq(TaskSerialProduct::getEnterpriseId, LansTools.getEnterPriseId())
                                .eq(TaskSerialProduct::getSerialCode, bean.getSerialCode()).count();
                        if (count_having>0){
                            throw new  RuntimeException(bean.getSerialCode()+"序列号已存在,请更改");
                        }
                    }
                    bean.setEnterpriseId(enterPriseId);
                    bean.setInventoryId(task.getInventoryId());
                    bean.setInventoryName(task.getInventoryName());
                    //关联关系
                    bean.setRkCode( code);
                    bean.setPtId(task.getPtId());
                    bean.setPtmId(task.getPtmId());
                    bean.setTaskId(task.getId());
                    bean.setTaskRkId(order.getId());
                    bean.setOrderSaleIds(orderSaleIds);
                    bean.setOrderItemSaleIds(orderItemSaleIds);
//                    list_serial_product.add(bean);
                }
                taskSerialProductService.saveBatch(list_serial_codes);

            }
            //5.仓库变动
            //1.查找本地local的库存---仓库变动
            List<InventoryItems> list_inventory_items_local = inventoryItemsService.getByGoodsAndDeptIds(Math.toIntExact(task.getGoodsId()), list_dept_ids);

            Inventory inventory_curr = inventoryService.getById(task.getInventoryId());
            if (!list_inventory_items_local.isEmpty()){
                InventoryItems inventory_local = list_inventory_items_local.get(0);
                //1.先查看机构是否有变动
//                if (inventory_local.getDeptId() != inventory_curr.getDeptId()){
//                    inventory_local.setDeptId(inventory_curr.getDeptId());
//                }
//                //2.查看仓库是否有变动
//                if (!Objects.equals(inventory_local.getInventoryId(), inventory_curr.getId())){
//                    //仓库有变动---那么就删除旧的仓库上的库存---然后后续重新添加即可
//                    inventory_local.setInventoryId(inventory_curr.getId());
//                }
                //更新库存量
                BigDecimal count_inventory = new BigDecimal(inventory_local.getCount()).add(task.getCurrInboundCount());
                inventoryItemsService.lambdaUpdate()
                        .set(InventoryItems::getDeptId,inventory_curr.getDeptId())
                        .set(InventoryItems::getInventoryId,inventory_curr.getId())
                        .set(InventoryItems::getCount,count_inventory.toString())
                        .eq(InventoryItems::getId,inventory_local.getId()).update();
                //增加生产入库流水记录
                inventoryFlowService.saveByTaskScRkItem(task,order,inventory_local);
            }else{ //没有的话,就新建
                InventoryItems inventory_items = new InventoryItems();
                inventory_items.setGoodsId(task.getGoodsId());
                inventory_items.setInventoryId(inventory_curr.getId());
                inventory_items.setDeptId(inventory_curr.getDeptId());
                inventory_items.setCount(task.getCurrInboundCount().toPlainString()); //设置数量
                inventory_items.setEnterpriseId(enterPriseId);
                //进行保存
                inventoryItemsService.save(inventory_items);
                //增加流水
                inventoryFlowService.saveByTaskScRkItem(task,order, inventory_items);
            }




          //销售详单状态更新
            if (!StrUtil.isEmptyIfStr(task.getOrderItemSaleIds())) {
                List<Long> list_orderItemSale_ids = Arrays.stream(task.getOrderItemSaleIds().split(",")).map(Long::valueOf).toList();
                //需要判断当前提交的任务货品是否和销售订单上的任务货品一致
                List<OrderItemSale> list_sale_items = orderItemSaleService.lambdaQuery().in(OrderItemSale::getId, list_orderItemSale_ids).list();
                List<OrderItemSale> list_sale_items_curr_goods= list_sale_items.stream().filter(item -> Long.valueOf(item.getGoodsId()).equals(task.getGoodsId())).toList();
                if (!list_sale_items_curr_goods.isEmpty()){ //如果是当前货品--才进行设置
                    List<Long> list_curr_goods_itemIds = list_sale_items_curr_goods.stream().map(OrderItemSale::getId).toList();
                    if (count_total_inbound.compareTo(task.getTaskCount()) >= 0) {//任务未完成
                        orderItemSaleService.lambdaUpdate().set(OrderItemSale::getProcessState, OrderSaleState.PROCESS_ALL_IN_STORE).in(OrderItemSale::getId,list_curr_goods_itemIds).update();
                    }else{
                        orderItemSaleService.lambdaUpdate().set(OrderItemSale::getProcessState,OrderSaleState.PROCESS_PARE_IN_STORE).in(OrderItemSale::getId,list_curr_goods_itemIds).update();
                    }
                }
            }


        }
        return  Result.success();
    }
}






























