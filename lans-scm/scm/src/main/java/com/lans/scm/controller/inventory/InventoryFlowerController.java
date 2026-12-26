package com.lans.scm.controller.inventory;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.InventoryFlowType;
import com.lans.scm.common.OrderType;
import com.lans.scm.json.FlowDetail;
import com.lans.scm.json.InventoryReportArg;
import com.lans.scm.service.*;
import com.lans.scm.util.CusPage;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("inventoryFlower")
public class InventoryFlowerController {
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    InventoryFlowService inventoryFlowService;
    @Autowired
    OrderItemSaleinvoutService orderItemSaleinvoutService;
    @Autowired
    OrderItemSaleService orderItemSaleService;
    @Autowired
    OrdersSaleService ordersSaleService;
    @Autowired
    TaskLlCkItemService taskLlCkItemService;
    @Autowired
    TaskService taskService;
    @Autowired
    PretaskService pretaskService;
    @Autowired
    PretaskmainService pretaskmainService;
    @Autowired
    TaskSerialProductService taskSerialProductService;
    @Autowired
    private PretaskbomItemService pretaskbomItemService;
    @Autowired
    private TaskScRkService taskScRkService;
    @Autowired
    private OrdersSaleReturnService ordersSaleReturnService;
    @Autowired
    private OrderItemSaleReturnService orderItemSaleReturnService;
    @Autowired
    private LendOrderService lendOrderService;
    @Autowired
    private LendOrderItemService lendOrderItemService;
    @Autowired
    private OrdersExchangeService ordersExchangeService;
    @Autowired
    private OrderItemExchangeService orderItemExchangeService;
    @Autowired
    private OrdersPickService ordersPickService;
    @Autowired
    private OrderItemPickService orderItemPickService;
    @Autowired
    private OrderItemPickReturnService orderItemPickReturnService;
    @Autowired
    private OrderItemChukuService orderItemChukuService;


    @GetMapping("/listGoodsFlower_pszx")
    public Result listGoodsFlower_pszx(int inventoryItemId, int currentPage, int pageSize) {
//        List<FlowerBean> list_flowers = new ArrayList<>();
//        InventoryItems item = inventoryItemsService.getById(inventoryItemId);
//        //1.订单列表----出库/入库
//        List<OrderItem> list_flower_orderItems = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
//                .eq(OrderItem::getGoodsId, item.getGoodsId())
//                .and(w -> w.eq(OrderItem::getOrderType, OrderType.CGYS).or().eq(OrderItem::getOrderType, OrderType.RK)));
//        //2.盘点单
//        List<PdItem> list_flower_pdItems = pdItemService.list(new LambdaQueryWrapper<PdItem>()
//                .eq(PdItem::getGoodsId, item.getGoodsId())
//                .isNotNull(PdItem::getCountPd) //盘点量，不为null的数据
//                .eq(PdItem::getInventoryId, item.getInventoryId()));
//
//        //3.合并
//        list_flower_orderItems.forEach(orderItem -> {
//            FlowerBean flowerBean = new FlowerBean();
//            flowerBean.setUpdateTime(DateUtils.date2string2(orderItem.getUpdateTime()));
////            flowerBean.setStoreCount(orderItem.getTempStoreCount());
//            int type = 0;
//            if (orderItem.getOrderType() == OrderType.CGYS) { //出库
//                type = FlowerBean.FlowerType.CK;
//                flowerBean.setCount(orderItem.getPsCount());
//            } else if (orderItem.getOrderType() == OrderType.RK) { //入库
//                type = FlowerBean.FlowerType.RK;
//                flowerBean.setCount(orderItem.getActualCount()); //入库
//            }
//            flowerBean.setType(type);
//            list_flowers.add(flowerBean);
//        });
//
//
//        list_flower_pdItems.forEach(pdItem -> {
//            FlowerBean flowerBean = new FlowerBean();
//            flowerBean.setUpdateTime(DateUtils.date2string2(pdItem.getUpdateTime()));
//            flowerBean.setCount(pdItem.getCountPd());
//            flowerBean.setStoreCount(pdItem.getCountPd());
//            flowerBean.setType(FlowerBean.FlowerType.PD);
//            list_flowers.add(flowerBean);
//        });
//        //4.将list_flower进行排序--依据更新时间倒序
//        list_flowers.sort((o1, o2) -> o2.getUpdateTime().compareTo(o1.getUpdateTime()));
//        //5.计算返回条目
//        int startIndex = (currentPage - 1) * pageSize;
//        int endIndex = startIndex + pageSize;
//        if (endIndex > list_flowers.size()) {
//            endIndex = list_flowers.size();
//        }
//        List<FlowerBean> list_records = list_flowers.subList(startIndex, endIndex);
//        CusPage<FlowerBean> cusPage = new CusPage<>();
//        cusPage.setCurrent(currentPage);
//        cusPage.setPages(list_flowers.size() % pageSize + 1);
//        cusPage.setRecords(list_records);
//        cusPage.setSize(pageSize);
//        cusPage.setTotal(list_flowers.size());
//        return Result.success(cusPage);

        return Result.success();
    }

    @GetMapping("/listGoodsFlower_md")
    public Result listGoodsFlower_md(int inventoryItemId, int currentPage, int pageSize) {

        InventoryItems inventoryItems = inventoryItemsService.getById(inventoryItemId);
        LambdaQueryWrapper<InventoryFlow> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(InventoryFlow::getInventoryId, inventoryItems.getInventoryId())
                .eq(InventoryFlow::getInventoryItemId, inventoryItemId)
                .orderByAsc(InventoryFlow::getCreateTime);

        Page<InventoryFlow> page = inventoryFlowService.page(new Page<>(currentPage, pageSize), queryWrapper);
        return Result.success(page);
    }

    @GetMapping("/listGoodsFlowerByInventoryItemId")
    public Result listGoodsFlowerByInventoryItemId(int inventoryItemId, String startDate, String endDate, int currPage, int pageSize) {

        String endDate2 = endDate + " 23:59:59";
        InventoryItems inventoryItems = inventoryItemsService.getById(inventoryItemId);
        LambdaQueryWrapper<InventoryFlow> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(InventoryFlow::getInventoryId, inventoryItems.getInventoryId())
                .eq(InventoryFlow::getInventoryItemId, inventoryItemId)
                .between(InventoryFlow::getCreateTime, startDate, endDate2)
                .orderByAsc(InventoryFlow::getCreateTime);

        Page<InventoryFlow> page = inventoryFlowService.page(new Page<>(currPage, pageSize), queryWrapper);
        page.getRecords().forEach(flow -> {
            String typeStr = InventoryFlowType.getType(flow.getType());
            flow.setTypeStr(typeStr);
        });
        //进行排序
        page.getRecords().sort((o1, o2) -> o2.getCreateTime().compareTo(o1.getCreateTime()));
        return Result.success(page);
    }


    @PostMapping("/loadInventoryFlows")
    public Result loadInventoryFlows(@RequestParam("currentPage") int currentPage, @RequestParam("pageSize") int pageSize, @RequestBody InventoryReportArg arg) {
        int enterPriseId = LansTools.getEnterPriseId();
        String startDate = arg.getDateRange().get(0);
        String endDate = arg.getDateRange().get(1) + " 23:59:59";

        LambdaQueryWrapper<InventoryFlow> query = new LambdaQueryWrapper<InventoryFlow>()
                .between(InventoryFlow::getCreateTime, startDate, endDate) //时间使用了
                .eq(InventoryFlow::getEnterpriseId, enterPriseId)
                .orderByDesc(InventoryFlow::getId);//使用倒序
        //仓库
        if (arg.getInventoryIds() != null && !arg.getInventoryIds().isEmpty()) {
            query.in(InventoryFlow::getInventoryId, arg.getInventoryIds());
        }
        //货品
        if (arg.getGoodsId() != null) {
            query.eq(InventoryFlow::getGoodsId, arg.getGoodsId());
        }
        //货品类别
        if (arg.getGoodsTypeIds() != null && !arg.getGoodsTypeIds().isEmpty()) {
            String goodsTypeIds = arg.getGoodsTypeIds().stream().map(String::valueOf).collect(Collectors.joining(","));
//            query.exists("select 1 from goods g where g.id = goodsId and g.goodsTypeId in ("+goodsTypeIds+")");
            query.inSql(InventoryFlow::getGoodsId, "select id from goods where goodsTypeId in (" + goodsTypeIds + ")");
        }

        //单据类型--还有时间
        if (arg.getInventoryFlowTypes() != null && !arg.getInventoryFlowTypes().isEmpty()) {
            query.in(InventoryFlow::getType, arg.getInventoryFlowTypes());
//            String inventoryFlowTypes = arg.getInventoryFlowTypes().stream().map(String::valueOf).collect(Collectors.joining(","));
//            query.apply("EXISTS (SELECT 1 FROM inventory_flow " +
//                            "WHERE inventory_flow.createTime >= {0} " +
//                            "AND inventory_flow.createTime <= {1} " +
//                            "AND inventory_flow.inventoryItemId = inventory_items.id " +
//                            "AND inventory_flow.type IN ({2}))",
//                    startDate, endDate, inventoryFlowTypes);
        }

        Page<InventoryFlow> page = inventoryFlowService.page(new Page<>(currentPage, pageSize), query);

        return Result.success(page);
    }

    /**
     * 库存流水详情
     * 销售出库只返回对应的原销售订单；生产领料出库只返回当前流水对应的任务与生产计划
     * 关联实体原样返回，不做数量计算与汇总
     */
    @GetMapping("/getFlowDetail")
    public Result getFlowDetail(Long flowId) {
        if (flowId == null) {
            return Result.error("库存流水id不能为空");
        }
        InventoryFlow flow = inventoryFlowService.getById(flowId);
        if (flow == null) {
            return Result.error("库存流水不存在");
        }

        Integer type = flow.getType();
        if (type == null) {
            return Result.error("库存流水类型为空");
        }

        FlowDetail detail = new FlowDetail();
        detail.setFlowId(flow.getId());
        detail.setType(type);


        if (type == InventoryFlowType.SALECHUKU) { //销售出库
            OrderItemSaleOut saleOutItem = orderItemSaleinvoutService.getById(flow.getItemId());
            OrderItemSale saleItem = orderItemSaleService.getById(saleOutItem.getSaleItemId());
            OrdersSale saleOrder = ordersSaleService.getById(saleItem.getOrderId());
            detail.setSaleOrder(saleOrder);

            if (!StrUtil.isEmptyIfStr(saleOutItem.getSerialCodeIds())){ //序列号
                String serial_code_ids = String.join(",", saleOutItem.getSerialCodeIds().split(","));
                List<TaskSerialProduct> list_task_serial_product = taskSerialProductService.lambdaQuery().inSql(TaskSerialProduct::getId, serial_code_ids).list();
                detail.setList_taskSerialProduct(list_task_serial_product); //绑定序列产品
            }

        } else if ( type == InventoryFlowType.SCRk){ //生产入库单
            //找到生产计划
            TaskScRk taskScRk = taskScRkService.getById(flow.getItemId());
            Task task = taskService.getById(taskScRk.getTaskId());
            detail.setTask(task); //绑定task
            detail.setTaskScRk(taskScRk);//对应的生产入库单
            bindTaskPretask(task, detail);//绑定pretask
            //序列产品
            if (taskScRk.isSn()){
                //序列产品--入库时 taskRkId 记录的是生产入库单id
                List<TaskSerialProduct> list_task_serial_product = taskSerialProductService.lambdaQuery().eq(TaskSerialProduct::getTaskRkId, taskScRk.getId()).list();
                detail.setList_taskSerialProduct(list_task_serial_product);
            }


        }else if (type == InventoryFlowType.SCLLCK) { //生产领料出库
            //生产50个成品--数码屏仪表总成也是生产50个---那么生产成品时候,进行领料仪表总成---这时候,是没有仪表程总序列号的--所以序列号是空的
            TaskLlCkItem llCkItem = taskLlCkItemService.getById(flow.getItemId());
            Task task = taskService.getById(llCkItem.getTid());
            if (!StrUtil.isEmptyIfStr(llCkItem.getSerialCodeIds())){ //序列号
                String serial_code_ids = String.join(",", llCkItem.getSerialCodeIds().split(","));
                List<TaskSerialProduct> list_task_serial_product = taskSerialProductService.lambdaQuery().inSql(TaskSerialProduct::getId, serial_code_ids).list();
                detail.setList_taskSerialProduct(list_task_serial_product);
            }
            //查看是否是序列的
            List<PretaskbomItem> list_pretask_bom_item = pretaskbomItemService.lambdaQuery().eq(PretaskbomItem::getGoodsId, llCkItem.getGoodsId())
                    .and(pretaskbomItem -> pretaskbomItem.eq(PretaskbomItem::getPtId, task.getPtId())
                            .or().eq(PretaskbomItem::getPtmId, task.getPtmId())).list();
            if (!list_pretask_bom_item.isEmpty()){
                PretaskbomItem pretaskbomItem = list_pretask_bom_item.get(0);
                if (pretaskbomItem.isSn()){
                    //是序列产品,那么---就需要校验---序列号与当前领用的数量是否一致
                    if (detail.getList_taskSerialProduct() == null || detail.getList_taskSerialProduct().size() != llCkItem.getCount().intValue()){
                        detail.setWarnInfo("序列号数量与领用数量不一致:可能是整体下单,当前序列产品属于中间过程,领料时还没生成序列号!");
                    }
                }
            }
            detail.setTask(task);//绑定工单
            bindTaskPretask(task, detail);//绑定pretask
        }else if (type == InventoryFlowType.SALETUIHUO) { //销售退货入库
            //itemId对应退货详单的id---退货详单->退货单->原销售订单
            OrderItemSaleReturn saleReturnItem = orderItemSaleReturnService.getById(flow.getItemId());
            if (saleReturnItem != null) {
                OrdersSaleReturn saleReturn = ordersSaleReturnService.getById(saleReturnItem.getOrderId());
                detail.setSaleReturn(saleReturn);
                if (saleReturn != null) {
                    detail.setSaleOrder(ordersSaleService.getById(saleReturn.getOrderSaleId()));
                }
                //序列号
                if (!StrUtil.isEmptyIfStr(saleReturnItem.getSerialCodeIds())) {
                    String serial_code_ids = String.join(",", saleReturnItem.getSerialCodeIds().split(","));
                    List<TaskSerialProduct> list_task_serial_product = taskSerialProductService.lambdaQuery()
                            .inSql(TaskSerialProduct::getId, serial_code_ids).list();
                    detail.setList_taskSerialProduct(list_task_serial_product);
                }
            }
        }else if (type == InventoryFlowType.EXCHANGEIN || type == InventoryFlowType.EXCHANGEOUT) { //换货退回入库/换货出库
            //itemId对应换货详单的id---换货详单->换货单
            OrderItemExchange exchangeItem = orderItemExchangeService.getById(flow.getItemId());
            if (exchangeItem != null) {
                OrdersExchange exchangeOrder = ordersExchangeService.getById(exchangeItem.getOrderId());
                detail.setExchangeOrder(exchangeOrder);
                detail.setExchangeItem(exchangeItem);
                if (exchangeOrder != null) {
                    detail.setSaleOrder(ordersSaleService.getById(exchangeOrder.getOrderSaleId()));
                }
            }
        }else if (type == InventoryFlowType.PICK) { //领料出库
            //itemId对应领料详单的id；历史流水itemId指向order_item_chuku.id,需要反查
            OrderItemPick pickItem = null;
            if (flow.getItemId() != null) {
                OrderItemPick candidate = orderItemPickService.getById(flow.getItemId());
                if (candidate != null && (flow.getGoodsId() == null || candidate.getGoodsId() == null
                        || flow.getGoodsId().intValue() == candidate.getGoodsId())) {
                    pickItem = candidate;
                }
            }
            if (pickItem == null && flow.getItemId() != null) {
                OrderItemChuku chukuItem = orderItemChukuService.getById(flow.getItemId());
                if (chukuItem != null && chukuItem.getOrderItemId() != null) {
                    pickItem = orderItemPickService.getById(chukuItem.getOrderItemId());
                }
            }
            if (pickItem != null) {
                OrdersPick pickOrder = ordersPickService.getById(pickItem.getOrderId());
                detail.setPickOrder(pickOrder);
                detail.setPickItem(pickItem);
            }
        }else if (type == InventoryFlowType.PICKRETURN) { //领料退料入库
            //itemId对应退料记录的id---退料记录->领料详单->领料单
            OrderItemPickReturn pickReturn = orderItemPickReturnService.getById(flow.getItemId());
            if (pickReturn != null) {
                detail.setPickReturn(pickReturn);
                if (pickReturn.getOrderItemId() != null) {
                    OrderItemPick pickItem = orderItemPickService.getById(pickReturn.getOrderItemId());
                    detail.setPickItem(pickItem);
                }
                if (pickReturn.getOrderId() != null) {
                    OrdersPick pickOrder = ordersPickService.getById(pickReturn.getOrderId());
                    detail.setPickOrder(pickOrder);
                }
            }
        }else if (type == InventoryFlowType.LENDCHUKU || type == InventoryFlowType.LENDRUKU) { //借出出库/借出归还入库
            //itemId对应借出详单的id---借出详单->借出单
            LendOrderItem lendItem = lendOrderItemService.getById(flow.getItemId());
            if (lendItem != null) {
                LendOrder lendOrder = lendOrderService.getById(lendItem.getOrderId());
                detail.setLendOrder(lendOrder);
                detail.setLendItem(lendItem);
                //序列号
                if (!StrUtil.isEmptyIfStr(lendItem.getSerialCodeIds())) {
                    String serial_code_ids = String.join(",", lendItem.getSerialCodeIds().split(","));
                    List<TaskSerialProduct> list_task_serial_product = taskSerialProductService.lambdaQuery()
                            .inSql(TaskSerialProduct::getId, serial_code_ids).list();
                    detail.setList_taskSerialProduct(list_task_serial_product);
                }
            }
        }else {
            return Result.error("暂不支持查看该类型的库存流水详情");
        }
        return Result.success(detail);

    }

    private void bindTaskPretask(Task task, FlowDetail detail) {


        if (task.getPtId() != null) {//绑定pretask或者pretaskmain
            Pretask pretask = pretaskService.getById(task.getPtId());
            detail.setPretask(pretask);
        } else if (task.getPtmId() != null) {
            Pretaskmain pretaskmain = pretaskmainService.getById(task.getPtmId());
            detail.setPretaskmain(pretaskmain);
            //主计划下可能有多个子计划，必须同时按主计划与企业过滤
            List<Pretask> list_pretasks = pretaskService.list(new LambdaQueryWrapper<Pretask>()
                    .eq(Pretask::getPtmId, pretaskmain.getId()));
            pretaskmain.setList_pretasks(list_pretasks);
        }
    }


}






















