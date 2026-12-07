package com.lans.scm.controller.reconcile;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.BillType;
import com.lans.scm.common.ReconcileItemState;
import com.lans.scm.common.ReconcileOrderState;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("reconcile")
public class ReconcileController {
    @Autowired
    OrderReconcileService orderReconcileService;
    @Autowired
    OrderItemReconcileService orderItemReconcileService;
    @Autowired
    OrderItemReconcileDetailService orderItemReconcileDetailService;
    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    OrdersPurchaseService ordersPurchaseService;
    @Autowired
    OrderItemPurchaseService orderItemPurchaseService;
    @Autowired
    DeptService deptService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    UserService userService;



    //需要时同一个供应商
//    @GetMapping("savePurchase")
//    @Transactional(rollbackFor = Exception.class)
//    public Result savePurchase( String orderPurchaseYsIds) {
//        int enterPriseId = LansTools.getEnterPriseId();
//        int billType = BillType.ZB2SUPPLIER;
//        //获取配送中心
//        Dept dept_pszx = deptService.getPszxDept(enterPriseId);
//        List<OrdersPurchase> list_order_ys_purchase = ordersPurchaseService.lambdaQuery().inSql(OrdersPurchase::getId, orderPurchaseYsIds).list();
//        OrdersPurchase orderPurchase_first = list_order_ys_purchase.get(0);
//        Integer supplierId = orderPurchase_first.getSupplierId();
//        String supplierName = orderPurchase_first.getSupplierName();
//
//        //2.构建对账单
//        for (OrdersPurchase order_purchase_ys : list_order_ys_purchase) {
//            OrderReconcile order_reconcile = new OrderReconcile();
//            order_reconcile.setOrderPurchaseYsId(order_purchase_ys.getId());
//            order_reconcile.setYsTime(order_purchase_ys.getYsTime());
//            order_reconcile.setYsMoney(order_purchase_ys.getYsSum());
//            order_reconcile.setBillType(billType);
//            order_reconcile.setCount(order_purchase_ys.getCount());
//            order_reconcile.setPurchaseDeptId(dept_pszx.getId());
//            order_reconcile.setPurchaseDeptName(dept_pszx.getDeptName());
//            order_reconcile.setSupplierId(supplierId);
//            order_reconcile.setEnterpriseId(enterPriseId);
//            order_reconcile.setOrderYsCode(order_purchase_ys.getCode());
//            order_reconcile.setSupplierName(supplierName);
//            order_reconcile.setCode("RCO-" + DateUtils.get_hms());
//            orderReconcileService.save(order_reconcile);
//
//            //3.构建对账详单
//            List<OrderItemPurchase> list_order_item_ys = orderItemPurchaseService.lambdaQuery().eq(OrderItemPurchase::getOrderId, order_purchase_ys.getId()).list();
//            for (OrderItemPurchase item_ys_purchase : list_order_item_ys) {
//                OrderItemReconcile item_reconcile = new OrderItemReconcile();
//                item_reconcile.setYsPurchaseItemId(item_ys_purchase.getId());
//                item_reconcile.setOrderPurchaseId(order_purchase_ys.getId());
//                item_reconcile.setOrderId(order_reconcile.getId());
//                item_reconcile.setBillType(billType);
//
//
//                item_reconcile.setGoodsId(item_ys_purchase.getGoodsId());
//                item_reconcile.setGoodsName(item_ys_purchase.getGoodsName());
//                item_reconcile.setGoodsSpec(item_ys_purchase.getSpec());
//                item_reconcile.setGoodsUnit(item_ys_purchase.getUnit());
//                item_reconcile.setPurchaseCount(item_ys_purchase.getPurchaseCount()); //使用采购量
//                item_reconcile.setOrderCount(item_ys_purchase.getRequireCount());
//                item_reconcile.setYsCount(item_ys_purchase.getYsCount());
//                item_reconcile.setYsPrice(item_ys_purchase.getYsPrice());
//                item_reconcile.setYsMoney(item_ys_purchase.getYsSum());
//                item_reconcile.setSupplierId(supplierId);
//                item_reconcile.setPurchaseDeptId(dept_pszx.getId());
//
//
//                orderItemReconcileService.save(item_reconcile);
//            }
//
//            //4.给验收单反写对账单id
//            boolean update = ordersPurchaseService.lambdaUpdate()
//                    .eq(OrdersPurchase::getId, order_purchase_ys.getId())
//                    .set(OrdersPurchase::getOrderReconcileId, order_reconcile.getId())
//                    .update();
//
//        }
//        return Result.success();
//    }



    @GetMapping("list")
    public Result list(@DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startTime,
                       @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endTime,
                       int currentPage, int pageSize) {

        LambdaQueryWrapper<OrderReconcile> wrapper = new LambdaQueryWrapper<OrderReconcile>()
                .eq(OrderReconcile::getEnterpriseId,LansTools.getEnterPriseId())
                .between(OrderReconcile::getCreateTime, startTime, endTime);
        Page<OrderReconcile> page = orderReconcileService.page(new Page<>(currentPage, pageSize), wrapper);
        for (OrderReconcile reconcile : page.getRecords()) {
            List<OrderItemReconcile> list_order_item_reconcile = orderItemReconcileService.lambdaQuery().eq(OrderItemReconcile::getOrderId, reconcile.getId()).list();
            reconcile.setList_items(list_order_item_reconcile);
        }
        return Result.success(page);
    }

    @GetMapping("getByIdWithItems")
    public Result getByIdWithItems(long  orderId){
        //获取配送中心
        User user = LansTools.getUser();
        Dept dept_pszx = deptService.getPszxDept(LansTools.getEnterPriseId());
        OrderReconcile reconcile = orderReconcileService.getById(orderId);
        boolean isGys = false;//站在配送中心视角
        if (reconcile.getBillType() == BillType.ZB2SUPPLIER){
            //总部对供应商----总部是采购方---当前用户的机构id和配送中心的机构id是一样的----那么当前是采购方,不是供货方
            isGys = Objects.equals(user.getSupplierId(), reconcile.getSupplierId());

        }
        List<OrderItemReconcile> list_order_item_reconcile = orderItemReconcileService.lambdaQuery().eq(OrderItemReconcile::getOrderId, reconcile.getId()).list();
        reconcile.setList_items(list_order_item_reconcile);
        for (OrderItemReconcile orderItemReconcile : list_order_item_reconcile) {

            //1.设置当前状态
            int reconcileState = getReconcileState(orderItemReconcile, isGys);
            orderItemReconcile.setReconcileState(reconcileState);
            //2.设置是否是原始数据----原始数据可以批量选择确认---不是就不可以了
            //修改为当有异议的时候---就不能进行批量选中---验证是否可行???




            //3.状态设置
            if (reconcileState != ReconcileItemState.UNSTART){
                //1.设置是否有异议
                if (orderItemReconcile.getYsPrice().compareTo(orderItemReconcile.getPrice())== 0
                        && orderItemReconcile.getYsCount().compareTo(orderItemReconcile.getCount())== 0){
                    orderItemReconcile.setDifferentReconcile( false);
                }else{
                    orderItemReconcile.setDifferentReconcile( true);
                }
                //2.设置是否是原始数据
            }else{ //未开始的---将验收量设置为对账量---默认的
                orderItemReconcile.setDifferentReconcile( false);

                orderItemReconcile.setPrice(orderItemReconcile.getYsPrice());
                orderItemReconcile.setCount(orderItemReconcile.getYsCount());
                orderItemReconcile.setMoney(orderItemReconcile.getYsMoney());
            }

            //4.是否是原始数据
            if (Objects.equals(orderItemReconcile.getCount(), orderItemReconcile.getYsCount())
                    &&Objects.equals(orderItemReconcile.getMoney(),orderItemReconcile.getYsMoney())
                    &&Objects.equals(orderItemReconcile.getPrice(),orderItemReconcile.getYsPrice())){
                orderItemReconcile.setOriginData(true);
            }



            //4.查找明细
            List<OrderItemReconcileDetail> list_details = orderItemReconcileDetailService.lambdaQuery()
                    .eq(OrderItemReconcileDetail::getReconcileItemId, orderItemReconcile.getId())
                    .orderByDesc(OrderItemReconcileDetail::getId)
                    .list();
            orderItemReconcile.setList_details(list_details);


        }
        return Result.success(reconcile);
    }

    @PostMapping("/pushText")
    public Result pushText(@RequestBody OrderItemReconcileDetail itemReconcileDetail) {
        User user = LansTools.getUser();
        //ps是在pc端填写的
        itemReconcileDetail.setUname(user.getNickname());
        itemReconcileDetail.setUid(user.getId());

       orderItemReconcileDetailService.save(itemReconcileDetail);
        return Result.success(itemReconcileDetail);
    }
    @PostMapping("/agreenSignle")
    @Transactional(rollbackFor = Exception.class)
    public Result agreenSignle(@RequestBody OrderItemReconcile itemReconcile) {
        //1.查找本地的
        OrderItemReconcile itemReconcile_local = orderItemReconcileService.getOne(new LambdaQueryWrapper<OrderItemReconcile>()
                .eq(OrderItemReconcile::getId, itemReconcile.getId()));
        if (itemReconcile.getVs() != itemReconcile_local.getVs()) {
            return  Result.error("数据版本不一致,请刷新后重试");
        }
        //获取配送中心
        User user = LansTools.getUser();
        Dept dept_pszx = deptService.getPszxDept(LansTools.getEnterPriseId());
        boolean isGys = false;//站在配送中心视角
        if (itemReconcile_local.getBillType() == BillType.ZB2SUPPLIER){
            //总部对供应商----总部是采购方---当前用户的机构id和配送中心的机构id是一样的----那么当前是采购方,不是供货方
            isGys = Objects.equals(user.getSupplierId(), itemReconcile.getSupplierId());
        }
        if (isGys) {
//            itemReconcile.setSupplierAgree(true);
        } else {
            itemReconcile.setPurchaserAgree(true);
        }
        itemReconcile.setVs(itemReconcile.getVs() + 1);



        orderItemReconcileService.saveOrUpdate(itemReconcile);
        boolean b = updateOrderReconcileStateForDoing(itemReconcile.getOrderId(), ReconcileOrderState.DOING);

        //检查两者是否都同意
        checkItemReconcileState(itemReconcile);

        //保存记录
        OrderItemReconcileDetail detail = new OrderItemReconcileDetail();
        detail.setReconcileItemId(itemReconcile.getId());
        detail.setPrice(itemReconcile.getPrice());
        detail.setCount(itemReconcile.getCount());
        detail.setMoney(itemReconcile.getMoney());
        detail.setUid(user.getId());
        detail.setUname(user.getNickname());
        detail.setPs("同意");
        orderItemReconcileDetailService.save( detail);


        //状态回传--是否有异议
        //是否有异议
        if (itemReconcile.getYsPrice().compareTo(itemReconcile.getPrice())== 0
                && itemReconcile.getYsCount().compareTo(itemReconcile.getCount())== 0){
            itemReconcile.setDifferentReconcile( false);
        }else{
            itemReconcile.setDifferentReconcile( true);
        }
        //3.查找明细---重新返回
        List<OrderItemReconcileDetail> list_details = orderItemReconcileDetailService.lambdaQuery()
                .eq(OrderItemReconcileDetail::getReconcileItemId, itemReconcile.getId())
                .orderByDesc(OrderItemReconcileDetail::getId)
                .list();
        itemReconcile.setList_details(list_details);
        return  Result.success(itemReconcile);
    }

    @PostMapping("/finishReconcileItem")
    @Transactional(rollbackFor = Exception.class)
    public Result finishReconcileItem(@RequestBody OrderItemReconcile itemReconcile) {

        //获取配送中心
        User user = LansTools.getUser();

        itemReconcile.setPurchaserAgree(true);
        itemReconcile.setSupplierAgree(true);
        itemReconcile.setFinishTime(DateUtils.get_hms2());
        itemReconcile.setVs(itemReconcile.getVs() + 1);

        orderItemReconcileService.saveOrUpdate(itemReconcile);
        boolean b = updateOrderReconcileStateForDoing(itemReconcile.getOrderId(), ReconcileOrderState.DOING);

        //校验整个单子是否都确认完成跟了
        checkOrderReconcileState(itemReconcile.getOrderId());

        //保存记录
        OrderItemReconcileDetail detail = new OrderItemReconcileDetail();
        detail.setReconcileItemId(itemReconcile.getId());
        detail.setPrice(itemReconcile.getPrice());
        detail.setCount(itemReconcile.getCount());
        detail.setMoney(itemReconcile.getMoney());
        detail.setUid(user.getId());
        detail.setUname(user.getNickname());
        detail.setPs("强制完成");
        orderItemReconcileDetailService.save( detail);


        //状态回传--是否有异议
        //是否有异议
        if (itemReconcile.getYsPrice().compareTo(itemReconcile.getPrice())== 0
                && itemReconcile.getYsCount().compareTo(itemReconcile.getCount())== 0){
            itemReconcile.setDifferentReconcile( false);
        }else{
            itemReconcile.setDifferentReconcile( true);
        }
        //3.查找明细---重新返回
        List<OrderItemReconcileDetail> list_details = orderItemReconcileDetailService.lambdaQuery()
                .eq(OrderItemReconcileDetail::getReconcileItemId, itemReconcile.getId())
                .orderByDesc(OrderItemReconcileDetail::getId)
                .list();
        itemReconcile.setList_details(list_details);
        return  Result.success(itemReconcile);
    }



    //批量提交---只能是初始值
    @PostMapping("/batchSubmit")
    @Transactional(rollbackFor = Exception.class)
    public Result batchSubmit(@RequestBody List<OrderItemReconcile> list) throws Exception {
        User user = LansTools.getUser();
        Dept dept_pszx = deptService.getPszxDept(LansTools.getEnterPriseId());
        boolean isGys = false;//站在配送中心视角
        OrderItemReconcile itemReconcile_first = list.get(0);
        if (itemReconcile_first.getBillType() == BillType.ZB2SUPPLIER){
            //总部对供应商----总部是采购方---当前用户的机构id和配送中心的机构id是一样的----那么当前是采购方,不是供货方
            isGys = Objects.equals(user.getSupplierId(), itemReconcile_first.getSupplierId());

        }
        boolean b = updateOrderReconcileStateForDoing(itemReconcile_first.getOrderId(), ReconcileOrderState.DOING);

        for (OrderItemReconcile itemReconcile : list) {
            //1.查找本地的
            OrderItemReconcile itemReconcile_local = orderItemReconcileService.getOne(new LambdaQueryWrapper<OrderItemReconcile>()
                    .eq(OrderItemReconcile::getId, itemReconcile.getId()));
            if (itemReconcile.getVs() != itemReconcile_local.getVs()) {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return  Result.error(itemReconcile_local.getGoodsName()+":数据版本不一致,请刷新后重试");
            }
            if (isGys) {
//            itemReconcile.setSupplierAgree(true);
            } else {
                itemReconcile.setPurchaserAgree(true);
            }
            itemReconcile.setVs(itemReconcile.getVs() + 1);
            orderItemReconcileService.saveOrUpdate(itemReconcile);
            //检查两者是否都同意
            checkItemReconcileState(itemReconcile);

            //保存记录
            OrderItemReconcileDetail detail = new OrderItemReconcileDetail();
            detail.setReconcileItemId(itemReconcile.getId());
            detail.setPrice(itemReconcile.getPrice());
            detail.setCount(itemReconcile.getCount());
            detail.setMoney(itemReconcile.getMoney());
            detail.setUid(user.getId());
            detail.setUname(user.getNickname());
            detail.setPs("批量提交");
            orderItemReconcileDetailService.save( detail);
        }
        return  Result.success();
    }
    private void checkItemReconcileState(OrderItemReconcile itemReconcile) {
        if (itemReconcile.isSupplierAgree() && itemReconcile.isPurchaserAgree()) {

            //1.更新对账单上的金额---固定
            BigDecimal money = itemReconcile.getCount().multiply(itemReconcile.getPrice());

            itemReconcile.setMoney(money);
            itemReconcile.setFinishTime(DateUtils.get_hms2());
            orderItemReconcileService.updateById(itemReconcile);

        }
        //校验整个单子是否都确认完成跟了
        checkOrderReconcileState(itemReconcile.getOrderId());



    }
    private void checkOrderReconcileState(long orderReconcileId) {
        List<OrderItemReconcile> list_items = orderItemReconcileService.lambdaQuery().eq(OrderItemReconcile::getOrderId, orderReconcileId).list();
        boolean allMatch = list_items.stream().allMatch(item -> !StrUtil.isEmptyIfStr(item.getFinishTime()));
        if (allMatch){
            //计算总的对账金额
            BigDecimal bg_total_reconcile_money = list_items.stream().map(OrderItemReconcile::getMoney).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
            //更新对账单金额
            boolean update = orderReconcileService.lambdaUpdate()
                    .eq(OrderReconcile::getId, orderReconcileId)
                    .set(OrderReconcile::getReconcileState,ReconcileOrderState.FINISHED)
                    .set(OrderReconcile::getReconcileMoney, bg_total_reconcile_money)
                    .set(OrderReconcile::getFinishTime, DateUtils.get_hms2())
                    .update();
        }
    }
    @PostMapping("/rejectSignle")
    @Transactional(rollbackFor = Exception.class)
    public Result rejectSignle(@RequestBody OrderItemReconcile itemReconcile) {
        //1.查找本地的
        OrderItemReconcile itemReconcile_local = orderItemReconcileService.getOne(new LambdaQueryWrapper<OrderItemReconcile>()
                        .eq(OrderItemReconcile::getId, itemReconcile.getId()));
        if (itemReconcile.getVs() != itemReconcile_local.getVs()) {
            return  Result.error("数据版本不一致,请刷新后重试");
        }
        //获取配送中心
        User user = LansTools.getUser();
        Dept dept_pszx = deptService.getPszxDept(LansTools.getEnterPriseId());
        boolean isGys = false;//站在配送中心视角
        if (itemReconcile_local.getBillType() == BillType.ZB2SUPPLIER){
            //总部对供应商----总部是采购方---当前用户的机构id和配送中心的机构id是一样的----那么当前是采购方,不是供货方
            isGys = Objects.equals(user.getSupplierId(), itemReconcile.getSupplierId());
        }
        System.out.println("isgys::"+isGys);
        if (isGys) {
//            itemReconcile.setSupplierAgree(true);
//            itemReconcile.setPurchaserAgree(false);
        } else {
            itemReconcile.setPurchaserAgree(true);
            itemReconcile.setSupplierAgree(false);
        }
        itemReconcile.setVs(itemReconcile.getVs() + 1);
        orderItemReconcileService.saveOrUpdate(itemReconcile);
        //保存记录

        OrderItemReconcileDetail detail = new OrderItemReconcileDetail();
        detail.setReconcileItemId(itemReconcile.getId());
        detail.setPrice(itemReconcile.getPrice());
        detail.setCount(itemReconcile.getCount());
        detail.setMoney(itemReconcile.getMoney());
        detail.setUid(user.getId());
        detail.setUname(user.getNickname());
        detail.setPs("提出异议");
        orderItemReconcileDetailService.save( detail);


        //重新查一遍,然后返回最新数据
        //1.设置状态
        if (isGys){

        }else{
            itemReconcile.setReconcileState(ReconcileItemState.AWAITOTHERSURE);
        }

        //2.设置是否有异议
        itemReconcile.setDifferentReconcile(true);
        //3.查找明细---重新返回
        List<OrderItemReconcileDetail> list_details = orderItemReconcileDetailService.lambdaQuery()
                .eq(OrderItemReconcileDetail::getReconcileItemId, itemReconcile.getId())
                .orderByDesc(OrderItemReconcileDetail::getId)
                .list();
        itemReconcile.setList_details(list_details);


        //对账单状态---修改未对账中
        boolean b = updateOrderReconcileStateForDoing(itemReconcile.getOrderId(), ReconcileOrderState.DOING);
        return Result.success(itemReconcile);

    }

   public boolean updateOrderReconcileStateForDoing(long orderId, int reconcileState){
       boolean update = orderReconcileService.lambdaUpdate()
               .eq(OrderReconcile::getId, orderId)
               .set(OrderReconcile::getReconcileState, reconcileState)
               .update();
       return update;
   }



    private int getReconcileState(OrderItemReconcile item,boolean isGys) {
        int reconcileState = ReconcileItemState.UNSTART;
        if (!item.isSupplierAgree() && !item.isPurchaserAgree()){
            return  reconcileState;
        }
        if (!StrUtil.isEmptyIfStr(item.getFinishTime())) {
            reconcileState = ReconcileItemState.FINISHED; //已对账
        } else {
            if (isGys){
                reconcileState = item.isSupplierAgree() ? ReconcileItemState.AWAITOTHERSURE : ReconcileItemState.AWAITSELFSURE; //待对方确认--待自己确认
            }else{
                reconcileState = item.isPurchaserAgree() ? ReconcileItemState.AWAITOTHERSURE : ReconcileItemState.AWAITSELFSURE;//待对方确认--待自己确认

            }
        }
        return reconcileState;
    }

    @GetMapping("exportExcelByOrderIds")
    public Result exportExcelByOrderIds(String orderIds){
        List<OrderReconcile> list = orderReconcileService.lambdaQuery()
                .inSql(OrderReconcile::getId, orderIds)
                .list();
        ArrayList<OrderItemReconcile> list_result = new ArrayList<>();
        for (OrderReconcile orderReconcile : list) {
            List<OrderItemReconcile> list_items = orderItemReconcileService.lambdaQuery()
                    .eq(OrderItemReconcile::getOrderId, orderReconcile.getId())
                    .list();
            for (OrderItemReconcile itemReconcile : list_items) {
                //设置验收单号---供应商名称---验收日期
                itemReconcile.setOrderYsCode(orderReconcile.getOrderYsCode());
                itemReconcile.setSupplierName(orderReconcile.getSupplierName());
                itemReconcile.setYsTime(orderReconcile.getYsTime());

            }
            list_result.addAll(list_items);
        }
        return Result.success(list_result);
    }
}







































