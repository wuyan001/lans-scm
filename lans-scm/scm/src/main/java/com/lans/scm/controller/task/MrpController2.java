package com.lans.scm.controller.task;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.GoodsSourceType;
import com.lans.scm.common.OrderExecuteState;
import com.lans.scm.common.PurchaseType;
import com.lans.scm.json.MrpLyDto;
import com.lans.scm.json.PurchaseInTransitInfo;
import com.lans.scm.service.*;
import com.lans.scm.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/mrp2")
public class MrpController2 {
    @Autowired
    PretaskmainService pretaskmainService;
    @Autowired
    PretaskbomItemService pretaskbomItemService;
    @Autowired
    PretaskService pretaskService;
    @Autowired
    DeptService deptService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    TaskService taskService;
    @Autowired
    PretaskitemService pretaskitemService;
    @Autowired
    GoodsService goodsService;

    @Autowired
    TaskLlService taskLlService;
    @Autowired
    private TaskLlItemService taskLlItemService;
    @Autowired
    OrderItemPurchaseService orderItemPurchaseService;
    @Autowired
    OrdersPurchaseService ordersPurchaseService;
    @Autowired
    OrderItemSaleService orderItemSaleService;
    @Autowired
    InventoryZyService inventoryZyService;


    /**
     * 不使用库存-----优先生产---直接按照各需要数量进行计算---不是按照上级影响下级来的
     */

    /**
     *
     * type
     * 1:运算过程用----------------------全部:物料,部件都有
     * 2:采购计划-----------------------只要物料
     * 3:生产计划-----------------------不要委外的
     * 4:委外计划-----------------------只要委外的
     */
    @PostMapping("/getMrpDynamicBomItemByPtmId")
    public Result getMrpDynamicBomItemByPtmId(@RequestParam("ptmId") long ptmId,
//                                              @RequestParam("type") int type,
//                                              @RequestParam(value="isNested",defaultValue = "true") boolean isNested ,
                                              @RequestBody List<MrpLyDto> list_ly) {
        Map<Integer, BigDecimal> map_ly_count = list_ly.stream().collect(Collectors.toMap(MrpLyDto::getGoodsId, MrpLyDto::getLyCount));
        //2.获取pretask
        List<Pretask> list_pretask = pretaskService.lambdaQuery().eq(Pretask::getPtmId, ptmId).list();
        //3.设置所有的占用量和物料的建议采购量
        List<PretaskbomItem> list = buildMrpDynamicResult(list_pretask, map_ly_count);
        //排序--从小到大
        list.sort(Comparator.comparingInt(PretaskbomItem::getLevel));
        return Result.success(list);
//        return buildMrpResult(list);


    }

    @PostMapping("/getMrpDynamicBomItemByPtId")
    public Result getMrpDynamicBomItemByPtId(@RequestParam("ptId") long ptId, @RequestBody List<MrpLyDto> list_ly) {
        Map<Integer, BigDecimal> map_ly_count = list_ly.stream().collect(Collectors.toMap(MrpLyDto::getGoodsId, MrpLyDto::getLyCount));
        //2.获取pretask
        Pretask pretask = pretaskService.getById(ptId);
        //3.设置所有的占用量和物料的建议采购量
        List<PretaskbomItem> list = buildMrpDynamicResult(List.of(pretask), map_ly_count);
        //排序--从小到大
        list.sort(Comparator.comparingInt(PretaskbomItem::getLevel));
        return Result.success(list);

//        return buildMrpResult(list);
    }

    @PostMapping("/addTasks")
    @Transactional(rollbackFor = Exception.class)
    public Result addTasks(@RequestBody List<PretaskbomItem> list_pretask_bomItems) {

        //1.一个bomitem一个任务
        int enterPriseId = LansTools.getEnterPriseId();
        String scdd_code = "SCDD" + System.currentTimeMillis();//生产订单
        String scgd_code = "SCGD" + System.currentTimeMillis();//生产工单
        String scll_code = "SCLL" + System.currentTimeMillis();//生产领料单

        //1.创建pretaskitem
        PretaskbomItem pretaskbomItem_first = list_pretask_bomItems.get(0);//用于设置ptid与ptmid

        //获取pretask---获取pretask上的销售单,销售详单的关联关系
       String orderSaleIds = null;
       String orderItemSaleIds = null;




        Pretaskitem pretaskitem = new Pretaskitem();
        pretaskitem.setCode(scdd_code);
        pretaskitem.setEnterpriseId(enterPriseId);

         List<Task> list_tasks; //已下载过的任务
        //todo  mrp计算----喜爱生产单----只进行一次--不允许多次下发生产了
        if (pretaskbomItem_first.getPtmId() != null){
            Pretaskmain pretaskmain = pretaskmainService.getById(pretaskbomItem_first.getPtmId());
            orderSaleIds = pretaskmain.getOrderSaleIds();
            orderItemSaleIds = pretaskmain.getOrderItemSaleIds();
            pretaskitem.setPtmId(pretaskbomItem_first.getPtmId());
            list_tasks = taskService.lambdaQuery().eq(Task::getPtmId, pretaskitem.getPtmId()).list();
            //更新需求订单状态
            pretaskService.lambdaUpdate()
                    .set(Pretask::getExecuteState, OrderExecuteState.executing)
                    .setSql("processPushedCount=processPushedCount+1")
                    .setSql("mrpCount=mrpCount+1")
                    .eq(Pretask::getPtmId,pretaskbomItem_first.getPtmId()).update();
        }else{
            Pretask pretask = pretaskService.getById(pretaskbomItem_first.getPtId());
            orderSaleIds = pretask.getOrderSaleIds();
            orderItemSaleIds = pretask.getOrderItemSaleIds();
            pretaskitem.setPtId(pretaskbomItem_first.getPtId());
            list_tasks = taskService.lambdaQuery().eq(Task::getPtId, pretaskitem.getPtId()).list();
            //更新需求订单状态
            pretaskService.lambdaUpdate()
                    .set(Pretask::getExecuteState, OrderExecuteState.executing)
                    .setSql("processPushedCount=processPushedCount+1")
                    .setSql("mrpCount=mrpCount+1")
                    .eq(Pretask::getId,pretaskbomItem_first.getPtId()).update();
        }
        pretaskitemService.save(pretaskitem);


        //2.创建task---到这里的都是部件--有子级的
        for (int i = 0; i < list_pretask_bomItems.size(); i++) {
            PretaskbomItem pretaskbomItem = list_pretask_bomItems.get(i);
            Goods goods = goodsService.getById(pretaskbomItem.getGoodsId());
//            GoodsSpu goodsSpu = goodsSpuService.getById(goods.getSpuId());

            String code = scgd_code + "-" + (i + 1);
            Task task = new Task();
            task.setGoodsId(Long.valueOf(pretaskbomItem.getGoodsId()));
            task.setGoodsName(pretaskbomItem.getGoodsName());
//            task.setProjectName(projectName);
            task.setUnit(pretaskbomItem.getUnit());
            task.setMaterialTypes(pretaskbomItem.getMaterialTypes());
            task.setSn(pretaskbomItem.isSn());
            //设置关联关系
            task.setOrderSaleIds(orderSaleIds);
            task.setOrderItemSaleIds(orderItemSaleIds);

            task.setBomLevel(pretaskbomItem.getLevel());//设置层级
            task.setSpec(pretaskbomItem.getSpec());
            task.setCode(code);
            //用来标记是否是最终的任务---不能用pid
            if (pretaskbomItem.getPtmId() != null){
                List<Pretask> list_orignals = pretaskService.lambdaQuery().eq(Pretask::getPtmId, pretaskbomItem.getPtmId()).eq(Pretask::getGoodsId, pretaskbomItem.getGoodsId()).list();
                if (!list_orignals.isEmpty()){
                    //计算需要入库的数量
                    BigDecimal count_need_ruku = list_orignals.stream().map(Pretask::getCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
                    task.setTotalNeedInboundCount(count_need_ruku);
                    //这是原始单
                    task.setProduct(true);
                }
            }else if (pretaskbomItem.getPtId() != null){
                List<Pretask> list_orignals = pretaskService.lambdaQuery().eq(Pretask::getId, pretaskbomItem.getPtId()).eq(Pretask::getGoodsId, pretaskbomItem.getGoodsId()).list();
                if (!list_orignals.isEmpty()){
                    //计算需要入库的数量
                    BigDecimal count_need_ruku = list_orignals.stream().map(Pretask::getCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
                    task.setTotalNeedInboundCount(count_need_ruku);
                    //这是原始单
                    task.setProduct(true);
                }
            }
            //1.设置关联关系
            task.setPtmId(pretaskbomItem.getPtmId());
            task.setPtId(pretaskbomItem.getPtId());
            task.setPtiId(pretaskitem.getId());
            task.setEnterpriseId(enterPriseId);
//            task.setSpuId(goods.getSpuId());
//            if (goodsSpu != null) {
//                task.setSpuName(goodsSpu.getName());
//            }

            //2.设置数量
            task.setTaskTotalCount(pretaskbomItem.getTaskCount());//任务总量
            task.setTaskCount(pretaskbomItem.getRequireCount());//当前任务的数量---------已经是减掉领用后的数量了
            task.setLyCount(pretaskbomItem.getLyCount());

            //计算工时
            BigDecimal task_work_hour = pretaskbomItem.getRequireCount().multiply(goods.getWorkHour());
            task.setWorkHour(task_work_hour);
            taskService.save(task);









            //3.创建此任务的领料单
            String ll_code = scll_code + "-" + (i + 1);

            TaskLl taskLl = new TaskLl();
            taskLl.setTaskId(task.getId());
            taskLl.setGoodsId(task.getGoodsId());
            taskLl.setGoodsName(task.getGoodsName());
            taskLl.setUnit(task.getUnit());
            taskLl.setSpec(task.getSpec());
            taskLl.setCode(ll_code);
            taskLl.setEnterpriseId(enterPriseId);
            taskLl.setCount(task.getTaskCount());
            taskLl.setLyCount(task.getLyCount()); //没有复位的操作---按理说--领料出库后就该复位了
            taskLl.setPtmId(task.getPtmId());
            taskLl.setPtId(task.getPtId());
            taskLl.setPtiId(task.getPtiId());

            //设置关联关系
            taskLl.setOrderSaleIds(orderSaleIds);
            taskLl.setOrderItemSaleIds(orderItemSaleIds);
            taskLlService.save(taskLl);


            ArrayList<TaskLlItem> list_task_ll_items = new ArrayList<>();
            //4.构建领料详单
            //a.查看是否有领用---有的话,直接将自己添加到详单中----自己不用给自己添加了

            //有生产量时才需要查看子级---如果没有的话,只把自己添加到领料单中就行了----这里需要生产的就是taskCount---因为前面task时候已经分割了
            if (task.getTaskCount().compareTo(BigDecimal.ZERO) > 0) {
                //a.需要查找这个pretaskbomitem的子级----只要一个层级就可以了
                List<PretaskbomItem> list_sub_bomitem = pretaskbomItemService.lambdaQuery()
                        .eq(PretaskbomItem::getPid, pretaskbomItem.getId())
                        .list();

                //isBujian---用来标记是否是部件---领料时候--部件是生产的--不用领料--只领取物料的就可以了
                for (PretaskbomItem subBomItem : list_sub_bomitem) {

                    TaskLlItem taskLlItem = generateTaskItemLlByPretaskBomItem(subBomItem);
                    taskLlItem.setPid(taskLl.getId());
                    taskLlItem.setTid(task.getId());
                    taskLlItem.setPtiId(task.getPtiId());
                    taskLlItem.setEnterpriseId(enterPriseId);
                    //数量设置
                    //计算比例---子级除以父级---计算比例--需要使用原始pretaskbomitem--因为当前的pretaskbomitem中taskcount已被修改
                    PretaskbomItem pretaskbomItem_original = pretaskbomItemService.getById(pretaskbomItem.getId());
                    BigDecimal ratio = subBomItem.getTaskCount().divide(pretaskbomItem_original.getTaskCount(), 2, RoundingMode.HALF_UP);
                    taskLlItem.setPickRatio(ratio);
                    //计算所需要领料的数量
                    BigDecimal count_total_ll = task.getTaskCount().multiply(ratio);//只需要当前任务的数量就可以了
                    //所需数量---子级部件中--就不管这个子级是要领用还是生产了---表明需要这么多就可以了---具体怎么领那就是具体生产这个子级部件的领料单来决定的了---只需表明需要的数量就可以了
                    taskLlItem.setCount(count_total_ll);
                    if (subBomItem.isHasNodes()) {//这个是部件---子级中存在部件-----那么就存在待将来做好后才会领料---不存在占用关系
//                        taskLlItem.setSourceType(GoodsSourceType.AWAITPROCESS);//待将来生产后再领取
                        //部件--因为还没有生产,所以就不存在占用
                        //部件----他的占用指的是------已经下单的明细中是否有占用的--有的话就是要领用的---先查看领用的任务中是否有领用的
                        List<Task> list_download_self_task = list_tasks.stream().filter(task2 -> Objects.equals(task2.getGoodsId(), subBomItem.getGoodsId().longValue()))
                                .filter(task2 -> task2.getLyCount().compareTo(BigDecimal.ZERO) > 0).toList();
                        //还需要计算当前一起提交的任务中是否有此明细
                        List<PretaskbomItem> list_curr_self_ly = list_pretask_bomItems.stream().filter(pretaskbomItem2 -> Objects.equals(pretaskbomItem2.getGoodsId(), subBomItem.getGoodsId()))
                                .filter(pretaskbomItem2 -> pretaskbomItem2.getLyCount().compareTo(BigDecimal.ZERO) > 0).toList();


                        //计算领用量--已下任务中的领用量----count_sub_task_ly没发现用处---一直是零

                        BigDecimal count_sub_task_ly = list_download_self_task.stream().map(Task::getLyCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
                        BigDecimal count_sub_ly = list_curr_self_ly.stream().map(PretaskbomItem::getLyCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);




                        //todo   这里确定了有bug----setNeedInvOutCount,setLyCount----这两个值是错误的
                        //todo   两个整机任务--一个8,一个9----都有仪表总成----一共17个
                        //todo   在mrp计算时,仪表总成从仓库中直接领用17个
                        //todo   那么在每个整机任务的仪表总成的领料当情况中---每个仪表总成neddInvOutCount,lyCount都是17---那么就错误了





                        //todo 是否是重复了---还有就是:依据各任务查询子级bom,然后和任务中部件进行比较--重复的部件需要扣减掉才可以
                        //todo 应当不重复---因为前端的任务是一起提交的----只能提交一次--所以计算的是所有的
                        BigDecimal count_ly_total = count_sub_task_ly.add(count_sub_ly);
                        taskLlItem.setNeedInvOutCount(count_ly_total);//此处的领用量---指的是需要从仓库中出的----动态变化的
//                        taskLlItem.setLyCount(count_ly_total); //此处的领用量---指的是需要从仓库中出的----固定不变的

                        //已有的领用中进行扣减



                    } else {//物料---那么就存在占用关系了
                        taskLlItem.setNeedInvOutCount(count_total_ll);
//                        taskLlItem.setLyCount(count_total_ll);//此处与需求量是一样的

                    }
                    list_task_ll_items.add(taskLlItem);
                }
            }
            //保存领料单
            taskLlItemService.saveBatch(list_task_ll_items);


            //计算占用的数量----看他是否有占用---一定是部件---因为是下单
            //todo   需要做限制: addTask--应当一起下发下来---不要分开下发
//            BigDecimal lyCount =  task.getLyCount();
//            if (lyCount.compareTo(BigDecimal.ZERO) > 0){
//                InventoryZy zy = new InventoryZy();
//                zy.setCount(lyCount);
//                zy.setPretaskId(task.getPtId());
//                zy.setEnterpriseId(enterPriseId);
//                inventoryZyService.save(zy);
//            }



        }

        //构建占用量
        List<PretaskbomItem> list_item_ly = list_pretask_bomItems.stream().filter(item -> item.getLyCount().compareTo(BigDecimal.ZERO) > 0).toList();
        //这个就是占用量---部件领用的--还有领料领用的---都是占用量
        for (PretaskbomItem item_bom : list_item_ly) {
            InventoryZy item = new InventoryZy();
            item.setGoodsId(item_bom.getGoodsId());
            item.setCount(item_bom.getLyCount());
            item.setEnterpriseId(enterPriseId);
            if (pretaskbomItem_first.getPtmId() != null){
                item.setPtmIds(item_bom.getPtmId()+"");
            }else{
                item.setPtIds(item_bom.getPtId()+"");
            }
            inventoryZyService.save(item);
        }


        //更新销售详单上的状态---状态修改为已下推
        if (!StrUtil.isEmptyIfStr(orderItemSaleIds)){
            orderItemSaleService.lambdaUpdate()
//                    .eq(OrderItemSale::getProcessState, OrderSaleState.PROCESS_INIT)
                    .set(OrderItemSale::getProcessState, OrderSaleState.PROCESS_PUSHED)
                    .inSql(OrderItemSale::getId, orderItemSaleIds).update();
        }
        return Result.success();
    }


    @PostMapping("/buildPurchaseItems")
    public Result buildPurchaseItems(@RequestBody List<PretaskbomItem> list_pretask_bomItems) {
        int enterPriseId = LansTools.getEnterPriseId();
//        Dept dept_jgzx = deptService.getByType(DeptType.ProcessingCenter, enterPriseId).get(0);

//        PretaskbomItem bomitem_first = list_pretask_bomItems.get(0);

        //1.将有采购量的过滤出来
        List<OrderItemPurchase> list_result = new ArrayList<>();

        List<PretaskbomItem> list = list_pretask_bomItems.stream().filter(item -> item.getPurchaseCount().compareTo(BigDecimal.ZERO) > 0).toList();
        for (PretaskbomItem pretaskBomItem : list) {
            OrderItemPurchase orderItemPurchase = new OrderItemPurchase();
            //1.基本信息
            orderItemPurchase.setGoodsId(pretaskBomItem.getGoodsId());
            orderItemPurchase.setGoodsName(pretaskBomItem.getGoodsName());
            orderItemPurchase.setUnit(pretaskBomItem.getUnit());
            orderItemPurchase.setSpec(pretaskBomItem.getSpec());
            if (null != pretaskBomItem.getPtmId()){
                orderItemPurchase.setPtmId(pretaskBomItem.getPtmId());
            }else{
                orderItemPurchase.setPtId(pretaskBomItem.getPtId());
            }
            orderItemPurchase.setEnterpriseId(enterPriseId);
//            orderItemPurchase.setDeptId(dept_jgzx.getId());
//            orderItemPurchase.setDeptName(dept_jgzx.getDeptName());
            //2.采购信息
            orderItemPurchase.setPurchaseCount(pretaskBomItem.getPurchaseCount());//采购量
            orderItemPurchase.setRequireCount(pretaskBomItem.getPurchaseCount());//需求量

            //3.仓库查询
            list_result.add(orderItemPurchase);
        }
        return Result.success(list_result);
    }


    @PostMapping("createPurchaseOrder")
    @Transactional(rollbackFor = Exception.class)
    public Result createPurchaseOrder(@RequestBody List<OrderItemPurchase> list) {

        OrderItemPurchase item_first = list.get(0);
        String code = "CGSQP" + DateUtils.get_hms();
        OrdersPurchase ordersPurchase = new OrdersPurchase();
        ordersPurchase.setCode(code);
        ordersPurchase.setEnterpriseId(LansTools.getEnterPriseId());
        ordersPurchase.setCount(list.size());

        //这里创建的是采购申请单
        ordersPurchase.setType(PurchaseType.request);

        //关联属性
        String orderSaleIds;
        String orderItemSaleIds;
        //3.设置关联关系
        if (item_first.getPtmId() != null){
            pretaskService.lambdaUpdate()
                    .set(Pretask::getExecuteState, OrderExecuteState.executing)
                    .setSql("purchasePushedCount=purchasePushedCount+1")
                    .setSql("mrpCount=mrpCount+1")
                    .eq(Pretask::getPtmId,item_first.getPtmId()).update();
            //获取关联属性
            ordersPurchase.setPtmId(item_first.getPtmId());
            ordersPurchase.setPtmIds(item_first.getPtmId()+"");
            Pretaskmain pretaskmain = pretaskmainService.getById(item_first.getPtmId());
             orderSaleIds = pretaskmain.getOrderSaleIds();
             orderItemSaleIds = pretaskmain.getOrderItemSaleIds();

        }else {
            pretaskService.lambdaUpdate()
                    .set(Pretask::getExecuteState, OrderExecuteState.executing)
                    .setSql("purchasePushedCount=purchasePushedCount+1")
                    .setSql("mrpCount=mrpCount+1")
                    .eq(Pretask::getId,item_first.getPtId()).update();
            //获取关联属性
            ordersPurchase.setPtId(item_first.getPtId());
            ordersPurchase.setPtIds(item_first.getPtId()+"");
            Pretask pretask = pretaskService.getById(item_first.getPtId());
             orderSaleIds = pretask.getOrderSaleIds();
             orderItemSaleIds = pretask.getOrderItemSaleIds();
        }

        //设置关联属性
        ordersPurchase.setOrderSaleIds(orderSaleIds);
        ordersPurchase.setOrderItemSaleIds(orderItemSaleIds);

        ordersPurchase.setFromType(OrderStateUtils.getOrderPurchaseFromType(ordersPurchase));

        ordersPurchaseService.save(ordersPurchase);

        for (OrderItemPurchase item : list) {
            Goods goods = goodsService.getById(item.getGoodsId());
            item.setMaterialTypes(goods.getMaterialTypes());
            //2.设置关联属性
            item.setOrderId(ordersPurchase.getId());
            item.setOrderSaleIds(orderSaleIds);
            item.setOrderItemSaleIds(orderItemSaleIds);
            item.setType(PurchaseType.request);//采购申请单类型

            //3.计算剩余量--
            BigDecimal count_remain = item.getPurchaseCount().subtract(item.getRequireCount());
//            item.setRemainCount(count_remain);
            if (item.getPtmId() != null){
                item.setPtId(null);
                item.setPtmIds(item.getPtmId()+"");//设置ptmIds
            }else{ //ptId一定是存在的
                item.setPtIds(item.getPtId()+"");//设置ptIds
            }
            //设置占用量---库存占用量----采购申请合并---ptIds,ptmIds----采购入库时候,需要转成占用量
            item.setZyCount(item.getRequireCount());
        }

        orderItemPurchaseService.saveBatch(list);
        return Result.success();
    }
    private TaskLlItem generateTaskItemLlByPretaskBomItem(PretaskbomItem pretaskbomItem) {
        TaskLlItem taskLlItem = new TaskLlItem();
        taskLlItem.setGoodsName(pretaskbomItem.getGoodsName());
        taskLlItem.setUnit(pretaskbomItem.getUnit());
        taskLlItem.setSn(pretaskbomItem.isSn());
        if (pretaskbomItem.getPtmId() != null){
            taskLlItem.setPtmId(pretaskbomItem.getPtmId());
        }else{
            taskLlItem.setPtId(pretaskbomItem.getPtId());
        }
//        taskLlItem.setPtmId(pretaskbomItem.getPtmId());
//        taskLlItem.setPtId(pretaskbomItem.getPtId());
        taskLlItem.setSpec(pretaskbomItem.getSpec());
        taskLlItem.setGoodsId(pretaskbomItem.getGoodsId());
        taskLlItem.setHasNodes(pretaskbomItem.isHasNodes());//是否有节点---是否是部件
        taskLlItem.setSourceType(GoodsSourceType.WAREHOUSE);//来源是仓库
        return taskLlItem;
    }


    private List<PretaskbomItem> buildMrpDynamicResult(List<Pretask> list_pretasks, Map<Integer, BigDecimal> map_ly_count) {
        int enterPriseId = LansTools.getEnterPriseId();
        //1.获取加工中心
//        Dept dept_jgzx = deptService.getByType(DeptType.ProcessingCenter, enterPriseId).get(0);
        List<Integer> list_dept_ids = deptService.getDeptIdsByTypes(enterPriseId, DeptType.PSZX, DeptType.ProcessingCenter);

        List<PretaskbomItem> list_all_items = new ArrayList<>();

        list_pretasks.forEach(pretask -> {
            //1.第一个pretask中有秤体总成; 第二个pretask是秤体总成,但是bom中没有秤体总成
            List<PretaskbomItem> list_bomitems = pretaskbomItemService.list(new LambdaQueryWrapper<PretaskbomItem>().eq(PretaskbomItem::getPtId, pretask.getId()));
            if (!list_bomitems.isEmpty()) {
                list_all_items.addAll(list_bomitems);
            }
        });

        //2.同一个货品---设置相同的路径,比例,层级---同一个货品--使用最大层级的数据
        Map<Integer, List<PretaskbomItem>> map_goodsId_list = list_all_items.stream().collect(Collectors.groupingBy(PretaskbomItem::getGoodsId));
        for (List<PretaskbomItem> list_goodsId_items : map_goodsId_list.values()) {
            //同一个货品获取层级最大的出来--然后统一设置
            PretaskbomItem pretaskbomItem_max_level = list_goodsId_items.stream().max(Comparator.comparingInt(PretaskbomItem::getLevel)).orElseThrow(() -> new RuntimeException("没有找到层级最大的节点,发生错误"));
            list_goodsId_items.forEach(item -> {
                item.setLevel(pretaskbomItem_max_level.getLevel());
                item.setBomItemIdPath(pretaskbomItem_max_level.getBomItemIdPath());
                item.setBomItemRatio(pretaskbomItem_max_level.getBomItemRatio());
            });
        }


        //3.对list_all_items依据层级进行排序----然后构造有序的map----依据list中的顺序构造map
        Map<Integer, List<PretaskbomItem>> map_goodsId_list2 = list_all_items.stream()
                // 1. 先按 level 排序（这样后续分组时，goodsId 的顺序会受 level 影响）
                .sorted(Comparator.comparingInt(PretaskbomItem::getLevel))
                // 2. 按 goodsId 分组，并用 LinkedHashMap 保持顺序
                .collect(Collectors.groupingBy(
                        PretaskbomItem::getGoodsId,
                        LinkedHashMap::new,  // 保持插入顺序（即按 level 排序后的顺序）
                        Collectors.toList()  // 不对 List 进行额外排序
                ));

        //4.进行构造------map应当排序---路径应当是从短到长
        List<PretaskbomItem> list_all_items_distinct = new ArrayList<>();
        for (List<PretaskbomItem> list_goodsId_items : map_goodsId_list2.values()) {
            //1.获取层级最大的-----获取一个最大的即可---pid为null,level是0---获取level最大的就可以
//            PretaskbomItem bomItem_first = list_goodsId_items.stream().max(Comparator.comparingInt(PretaskbomItem::getLevel)).orElseThrow(() -> new RuntimeException("没有找到层级最大的节点,发生错误"));
            PretaskbomItem bomItem_first = list_goodsId_items.get(0);//前面已经做了排序--随意取一个就可以

            //2.历史任务计算
            List<Task> list_task = null;
            if (bomItem_first.getPtmId() != null) {
                list_task = taskService.lambdaQuery().eq(Task::getPtmId, bomItem_first.getPtmId()).eq(Task::getGoodsId, bomItem_first.getGoodsId()).list();
            } else {
                list_task = taskService.lambdaQuery().eq(Task::getPtId, bomItem_first.getPtId()).eq(Task::getGoodsId, bomItem_first.getGoodsId()).list();
            }
            //a.所有的领用量----历史任务中+当前领用中的
            //a.计算历史任务中的领用
            BigDecimal count_tasks_ly = list_task.stream().map(Task::getLyCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);

            //2.先设置--领用时,造成的储备量
            BigDecimal bg_lycount = map_ly_count.get(bomItem_first.getGoodsId());
            if (bg_lycount != null && bg_lycount.compareTo(BigDecimal.ZERO) > 0) {
                bomItem_first.setLyCount(bg_lycount);//在这里设置了一个领用量
                count_tasks_ly = count_tasks_ly.add(bg_lycount);
            }


            if (count_tasks_ly.compareTo(BigDecimal.ZERO) > 0) {//这个就是领用了
                //3.计算影响所有下级部件和物料
                List<PretaskbomItem> list_sub_bomitems = null;
                if (bomItem_first.getPtmId() != null) {
                    list_sub_bomitems = pretaskbomItemService.list(new LambdaQueryWrapper<PretaskbomItem>()
                            .eq(PretaskbomItem::getPtmId, bomItem_first.getPtmId())
                            .ne(PretaskbomItem::getId, bomItem_first.getId())
                            .likeRight(PretaskbomItem::getBomItemIdPath, bomItem_first.getBomItemIdPath()));
                } else {
                    list_sub_bomitems = pretaskbomItemService.list(new LambdaQueryWrapper<PretaskbomItem>()
                            .eq(PretaskbomItem::getPtId, bomItem_first.getPtId())
                            .ne(PretaskbomItem::getId, bomItem_first.getId())
                            .likeRight(PretaskbomItem::getBomItemIdPath, bomItem_first.getBomItemIdPath()));
                }
                //先做一个排序---不用排了---前面已经排过了
//                list_sub_bomitems.sort(Comparator.comparingInt(PretaskbomItem::getLevel));
                //当前节点的比例
                String[] split_out = bomItem_first.getBomItemRatio().split(",");
                //获取最后一个
                BigDecimal out_ratio = new BigDecimal(split_out[split_out.length - 1]);
                for (PretaskbomItem subItem : list_sub_bomitems) {
                    //获取ratio中的最后一个
                    String[] split = subItem.getBomItemRatio().split(",");
                    BigDecimal subItem_ratio = new BigDecimal(split[split.length - 1]);
                    //依据外部的领用,更改下级部件和物料的---储备量
                    //a.计算比例
                    BigDecimal ratio = subItem_ratio.divide(out_ratio, 2, RoundingMode.HALF_UP);
                    //b.由外部导致的储备量是:

                    BigDecimal count_stocked = count_tasks_ly.multiply(ratio);
                    //应当从map中取出来,然后再修改储备量----并且取路径最长的--和上面保持一致
                    PretaskbomItem pretask_fist_temp = map_goodsId_list.get(subItem.getGoodsId()).stream().max(Comparator.comparingInt(PretaskbomItem::getLevel)).orElseThrow(() -> new RuntimeException("没有找到层级最大的节点,发生错误"));
                    //c.总共的储备量是---已经收了任务的影响了
                    BigDecimal count_stocked_total = pretask_fist_temp.getUpperSockedCount().add(count_stocked);
                    pretask_fist_temp.setUpperSockedCount(count_stocked_total);
                }
                //然后移除掉----不移除也可以的
//                map_ly_count.remove(bomItem_first.getGoodsId());
            }


            //a.预留合并的子级
//            List<Long> list_children_ids = list_goodsId_items.stream().map(PretaskbomItem::getId).toList();
//            bomItem_first.setChildrenIds(list_children_ids);

            //a.任务总量
            BigDecimal task_count_total = list_goodsId_items.stream().map(PretaskbomItem::getTaskCount).reduce(BigDecimal.ZERO, BigDecimal::add);

            //b.库存总量---不需要使用虚拟的---直接重新查询即可
//            BigDecimal count_total_inventory = inventoryItemsService.getInventoryCount(bomItem_first.getGoodsId(), dept_jgzx.getId());
            BigDecimal count_total_inventory = inventoryItemsService.getInventoryCountByDeptIds(bomItem_first.getGoodsId(), list_dept_ids);

            //c.任务需求量

            //需求量= 任务总量 - 领用量 - 储备量 - 已下推的任务量--------------部件,物料都适用
            BigDecimal count_task_pushed = list_task.stream().map(Task::getTaskCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
            BigDecimal require_count = BigDecimal.ZERO;

            if (bomItem_first.isHasNodes()) {//部件
//                 require_count = task_count_total.subtract(bomItem_first.getLyCount()).subtract(bomItem_first.getUpperSockedCount()).subtract(count_task_pushed);
                //需求量= 任务总量 - 领用量(历史领用+当前领用) - 储备量 - 已下推的任务量
                require_count = task_count_total.subtract(count_tasks_ly).subtract(bomItem_first.getUpperSockedCount()).subtract(count_task_pushed);

            } else {//物料
                require_count = task_count_total.subtract(bomItem_first.getUpperSockedCount());

            }

            bomItem_first.setInventoryCount(count_total_inventory);//库存量
            bomItem_first.setTaskCount(task_count_total);//任务总量
            bomItem_first.setTaskPushedCount(count_task_pushed);//已下推的任务量
            bomItem_first.setTaskLyCount(count_tasks_ly);//任务中的领用量
            bomItem_first.setRequireCount(require_count);//需求量


            //d.建议采购量 = 是物料-----然后需求量-储备量大于库存总量---那么就是采购
//            if (!bomItem_first.isHasNodes()) {
//                if (count_total_inventory.compareTo(bomItem_first.getRequireCount()) >= 0) {//库存够了---但需要排除所有占用的
//                    //计划领用量--直接就是需求量
//                    bomItem_first.setLyCount(bomItem_first.getRequireCount());
//                } else {//库存不够---那么就将仓库中全用了
//                    bomItem_first.setLyCount(count_total_inventory);
//                    //计算建议采购量
//                    BigDecimal count_purchase = bomItem_first.getRequireCount().subtract(count_total_inventory);
//                    bomItem_first.setPurchaseCount(count_purchase);
//                }
//            }

            //计算---当前企业内---库存的占用量----部件和物料都可以计算
//            List<TaskLlItem> list_zy_items = taskLlItemService.lambdaQuery()
//                    .eq(TaskLlItem::getEnterpriseId, enterPriseId)
//                    .eq(TaskLlItem::getGoodsId, bomItem_first.getGoodsId())
//                    .gt(TaskLlItem::getZyCount, BigDecimal.ZERO).list();
//            BigDecimal count_total_zy = list_zy_items.stream().map(TaskLlItem::getZyCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
//            BigDecimal count_inventory_canuse = count_total_inventory.subtract(count_total_zy).max(BigDecimal.ZERO); //库存可用量最小为0----计算的结果可以小于0
//            bomItem_first.setInventoryZyCount(count_total_zy);//设置占用量
//            //库存可用量计算----最小为0
//            bomItem_first.setInventoryCanUseCount(count_inventory_canuse);




            //2.在销售出库那里就占用住了的
            BigDecimal inventoryZyCount = inventoryZyService.getZyCount(bomItem_first.getGoodsId());

            //库存可用量
            BigDecimal count_inventory_canuse = count_total_inventory.subtract(inventoryZyCount).max(BigDecimal.ZERO);

            bomItem_first.setInventoryZyCount(inventoryZyCount);//设置占用量
            //库存可用量计算----最小为0
            bomItem_first.setInventoryCanUseCount(count_inventory_canuse);


            //物料的领用量和建议采购量
            if (!bomItem_first.isHasNodes()) {//物料
                //1.计划领用量 = 库存量 - 库存占用量 (最小为0,最大为物料净需求)
                //1.计划领用量 = 库存量 - 库存占用量 -----------------也就是库存可用量

                //库存可用量与净需求进行比较----大于净需求领用量就是净需求/ 小于净需求领用量就是库存可用量
                if (count_inventory_canuse.compareTo(bomItem_first.getRequireCount()) >= 0) {
                    bomItem_first.setLyCount(bomItem_first.getRequireCount());
                } else {//库存可用量小于净需求
                    bomItem_first.setLyCount(count_inventory_canuse); //那么就全部领取了----前面已做了限制--最小就是0

                }


                //2.采购在途量,采购在途占用量---计算
//                List<OrderItemPurchase> list_purchase_items = orderItemPurchaseService.lambdaQuery().eq(OrderItemPurchase::getGoodsId, bomItem_first.getGoodsId())
//                        .isNull(OrderItemPurchase::getStorageTime).list();
//
//                BigDecimal count_purchase_in_transit = new BigDecimal("0.0");//采购在途量
//                BigDecimal count_purchase_in_transit_zy = new BigDecimal("0.0");//采购在途占用量
//                BigDecimal count_purchase_in_transit_available = new BigDecimal("0.0");//采购在途可用量
//
//                for (OrderItemPurchase purchaseItem : list_purchase_items) {
//                    count_purchase_in_transit = count_purchase_in_transit.add(purchaseItem.getPurchaseCount());
//                    count_purchase_in_transit_zy = count_purchase_in_transit_zy.add(purchaseItem.getRequireCount());
//                    count_purchase_in_transit_available = count_purchase_in_transit_available.add(purchaseItem.getRemainCount());
//                }

                //2.采购在途量,采购在途占用量---计算
                PurchaseInTransitInfo purchaseInTransitInfo = orderItemPurchaseService.getPurchaseInTransitInfo(bomItem_first.getGoodsId());
                BigDecimal count_purchase_in_transit = purchaseInTransitInfo.getPurchaseInTransitCount();//采购在途量
                BigDecimal count_purchase_in_transit_zy = purchaseInTransitInfo.getPurchaseInTransitZyCount();//采购在途占用量
                BigDecimal count_purchase_in_transit_available = purchaseInTransitInfo.getCount_purchase_in_transit_available();//采购在途可用量






                //3.查出自己的采购占用量
                List<OrderItemPurchase> list_purchase_items_self;
                if (bomItem_first.getPtmId() != null){
                    list_purchase_items_self = orderItemPurchaseService.lambdaQuery().eq(OrderItemPurchase::getGoodsId, bomItem_first.getGoodsId())
                            .eq(OrderItemPurchase::getPtmId, bomItem_first.getPtmId()).list();
                }else{
                     list_purchase_items_self = orderItemPurchaseService.lambdaQuery().eq(OrderItemPurchase::getGoodsId, bomItem_first.getGoodsId())
                            .eq(OrderItemPurchase::getPtId, bomItem_first.getPtId()).list();
                }
                //自身采购占用量
                BigDecimal count_purchase_zy_self = list_purchase_items_self.stream().map(OrderItemPurchase::getPurchaseCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);


                bomItem_first.setPurchaseInTransitCount(count_purchase_in_transit);//在途量
                bomItem_first.setPurchaseInTransitZyCount(count_purchase_in_transit_zy);//在途占用量
                //3.计划采购量 =净需求-库存可用量-采购在途可用量
                //a.库存可用量+在途可用量 > 净需求，计划采购量为0
                //b.库存可用量+在途可用量 <净需求，计划采购量=净需求-库存可用量-采购在途可用量
//                BigDecimal count_suggest_purchase = bomItem_first.getRequireCount().subtract(count_inventory_canuse).subtract(count_purchase_in_transit_available);


                //建议采购量 = 净需求+库存占用量 - 采购在途量

                //如果自己已有下发任务---那么就可能有自己占用量--如果有的话,先扣减掉
                //否则最终计算的建议采购量是----占用量+需求量(会加两次)
//                List<TaskLlItem> list_self_task_llitems = list_zy_items.stream().filter(taskLlItem -> Objects.equals(taskLlItem.getPtmId(), bomItem_first.getPtmId()) && Objects.equals(taskLlItem.getPtId(), bomItem_first.getPtId())).toList();
                //计算自己在任务中总的占用量
//                BigDecimal count_self_zy = list_self_task_llitems.stream().map(TaskLlItem::getZyCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);

//                BigDecimal temp_count_total_zy = count_total_zy.subtract(count_self_zy); //库存占用量 = 总的库存占用量 - 自己占用量---计算采购时,要不会累加两次

//                BigDecimal count_suggest_purchase = bomItem_first.getRequireCount().add(temp_count_total_zy)
//                        .subtract(count_purchase_zy_self)//建议采购占用量---需要减掉自己占用量
//                        .subtract(count_purchase_in_transit_available);

//                BigDecimal count_suggest_purchase = BigDecimal.ZERO;
               //自己的缺少量
                BigDecimal count_lost = bomItem_first.getRequireCount().subtract(count_purchase_zy_self);

                if (count_lost.compareTo(BigDecimal.ZERO) > 0) {
                    //还需要和库存可用量进行比较---如果大于库存可用量
                    if (count_inventory_canuse.compareTo(count_lost)> 0){
                        bomItem_first.setPurchaseCount(BigDecimal.ZERO);
                    }else{ //库存中可用量小于缺少量
                        BigDecimal count_suggest_purchase = count_lost.subtract(count_inventory_canuse).subtract(count_purchase_in_transit_available);
                        if (count_suggest_purchase.compareTo(BigDecimal.ZERO) >0 ){
                            bomItem_first.setPurchaseCount(count_suggest_purchase);
                        }else{ //加上采购在途量后-----小于0了---那么就不需要进行采购了
                            bomItem_first.setPurchaseCount(BigDecimal.ZERO);
                        }
                    }
                } else {
                    bomItem_first.setPurchaseCount(BigDecimal.ZERO);
                }
            } else {//部件
                //1.计划领用量 = 库存量 - 库存占用量
//                bomItem_first.setLyCount(BigDecimal.ZERO);
            }


            list_all_items_distinct.add(bomItem_first);
        }
        return list_all_items_distinct;

    }

}






















