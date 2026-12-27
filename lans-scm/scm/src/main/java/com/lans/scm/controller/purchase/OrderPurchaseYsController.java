package com.lans.scm.controller.purchase;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.BillType;
import com.lans.scm.common.DeliveryType;
import com.lans.scm.common.PurchaseType;
import com.lans.scm.common.YsType;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

@RequestMapping("/orderPurchaseYs")
@RestController
public class OrderPurchaseYsController {

    @Autowired
    OrdersPurchaseService ordersPurchaseService;

    @Autowired
    OrderItemPurchaseService orderItemPurchaseService;
    @Autowired
    DeptService deptService;
    @Autowired
    private OrderItemSaleService orderItemSaleService;
    @Autowired
    OrderItemPurchaseDetailService orderItemPurchaseDetailService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    OrderReconcileService orderReconcileService;


    @GetMapping("/generatePurchaseYsOrder")
    @Transactional(rollbackFor = Exception.class)
    public Result generatePurchaseYsOrder(String orderIds) { //一个供应商一个订单

        //1.获取到总部
        int enterPriseId = LansTools.getEnterPriseId();
        Dept dept_pszx = deptService.getPszxDept(enterPriseId);


        //1.先查找出来
        List<OrdersPurchase> list_orders = ordersPurchaseService.list(new LambdaQueryWrapper<OrdersPurchase>()
                .inSql(OrdersPurchase::getId, orderIds));
        for (OrdersPurchase order : list_orders) {
            List<OrderItemPurchase> list_items = orderItemPurchaseService.list(new LambdaQueryWrapper<OrderItemPurchase>()
                    .eq(OrderItemPurchase::getOrderId, order.getId()));

            //2.拷贝---生成采购验收单
            OrdersPurchase order_ys = new OrdersPurchase();

            BeanUtils.copyProperties(order, order_ys, "id");
            order_ys.setPids(order.getId() + "");//理应:一一对应
            order_ys.setRelationId(order.getId());//理应:一一对应
            order_ys.setCode("CGYSD" + DateUtils.get_hms() + order.getSupplierId());
            order_ys.setType(PurchaseType.ys);
//            order_ys.setYsDeptId(dept_pszx.getId());
            //3.保存总部采购验收单
            ordersPurchaseService.save(order_ys);


            HashMap<Integer, List<OrderItemPurchase>> map_mdId_listOrderItemPurchase = new HashMap<>();


            //4.拷贝详单
            for (OrderItemPurchase item : list_items) {
                OrderItemPurchase item_ys = new OrderItemPurchase();
                //此处--从门店进行的关联---不需要处理---因为是一一对应的,直接拷贝过来即可
                BeanUtils.copyProperties(item, item_ys, "id");
                item_ys.setOrderId(order_ys.getId());
                item_ys.setPids(item.getId() + "");//理应:一一对应
                item_ys.setRelationId(item.getId());//理应:一一对应
                item_ys.setType(PurchaseType.ys);
                orderItemPurchaseService.save(item_ys);

                //更新申购申请单---详单上的状态---设置他的下级id
                boolean update = orderItemPurchaseService.lambdaUpdate()
                        .set(OrderItemPurchase::getChildrenYsItemId, item_ys.getId())
                        .eq(OrderItemPurchase::getId, item.getId()).update();
                //回写配送方式---直送也需要进行回写
                //1.生成对应关系
//                if (!StrUtil.isEmptyIfStr(item.getOrderItemSaleIds())){
                if (!StrUtil.isEmptyIfStr(item.getOrderItemSaleIds())){
                    List<Long> list_order_item_ids = LansTools.toLongIds(item.getFromMdOrderItemIds());
                    for (Long orderItemId : list_order_item_ids) {
                        if (order.getDeliveryType() == DeliveryType.DAISONG){
                            OrderItem orderItem = orderItemService.getById(orderItemId);
                            OrderItemPurchaseDetail detail = new OrderItemPurchaseDetail();
                            detail.setItemPurchaseId(item_ys.getId());
                            detail.setMdId(orderItem.getMdId());
                            detail.setMdOrderCount(new BigDecimal(orderItem.getOrderCount()));
                            detail.setOrderItemId(orderItemId);
                            detail.setZbSupplierId(order.getSupplierId());
                            detail.setZbSupplierName(order.getSupplierName());
                            orderItemPurchaseDetailService.save(detail);
                        }
                            //代送/直送---都需要进行更新的
                            orderItemService.lambdaUpdate()
                                    .set(OrderItem::getDeliveryType,order.getDeliveryType())
                                    .eq(OrderItem::getId,orderItemId)
                                    .update();
                        }
                    }
//                else{//直送的--需要将order_item_detail进行删除
//                    if (!StrUtil.isEmptyIfStr(item.getOrderItemSaleIds())){
//                        List<Long> list_order_item_ids = Arrays.stream(item.getFromMdOrderItemIds().split(",")).map(Long::parseLong).toList();
//                        for (Long orderItemId : list_order_item_ids) {
//
//                            //进行删除
//                            orderItemPurchaseDetailService.lambdaUpdate()
//                                    .eq(OrderItemPurchaseDetail::getOrderItemId,orderItemId)
//                                    .remove();
//                            orderItemService.lambdaUpdate()
//                                    .set(OrderItem::getDeliveryType,order.getDeliveryType())
//                                    .eq(OrderItem::getId,orderItemId)
//                                    .update();
//                        }
//                    }
//
//                }
            }
        }
        //5.给原采购订单--回写转换时间
        String hms = DateUtils.get_hms2();

        ordersPurchaseService.lambdaUpdate()
                .set(OrdersPurchase::getConvertNextOrderTime, hms)
                .inSql(OrdersPurchase::getId, orderIds).update();

        return Result.success();
    }

    @GetMapping("/list")
    public Result list(int currentPage, int pageSize, LocalDate startDate, LocalDate endDate, int purchaseType,
                       @RequestParam(required = false) Integer payState) {
        //1.获取总部
        Dept dept_pszx = deptService.getPszxDept(LansTools.getEnterPriseId());
        LocalDate endDate2 = endDate.plusDays(1);//手动增加一天---因为createtime是datetime格式
        LambdaQueryWrapper<OrdersPurchase> wrapper = new LambdaQueryWrapper<OrdersPurchase>()
                .eq(OrdersPurchase::getEnterpriseId, LansTools.getEnterPriseId())
//                .eq(OrdersPurchase::getYsDeptId,dept_pszx.getId())//只获取总部的
                .between(OrdersPurchase::getCreateTime, startDate, endDate2)
                .eq(OrdersPurchase::getType, PurchaseType.ys)
                .orderByDesc(OrdersPurchase::getCreateTime);//获取采购订单
//                .isNotNull(OrdersPurchase::getSupplierId);//已有设置有供应商id的才是采购单---否则是采购申请单

        if (purchaseType == 1) { //全部

        } else if (purchaseType == 2) {//未验收
            wrapper.isNull(OrdersPurchase::getConvertNextOrderTime)
                    .isNull(OrdersPurchase::getYsTime)
                    .eq(OrdersPurchase::getYsCount,0);
        } else if (purchaseType == 3) {//部分验收
           wrapper.gt(OrdersPurchase::getYsCount,0)
                   .apply("ysCount < count");
        }else  if (purchaseType == 4){//已验收
            wrapper.isNotNull(OrdersPurchase::getYsTime);
        }else  if (purchaseType == 5){//已入库
            wrapper.isNotNull(OrdersPurchase::getConvertNextOrderTime);
        }
        //付款状态过滤:0未付款,1部分付款,2已付款;空为全部
        if (payState != null) {
            wrapper.eq(OrdersPurchase::getPayState, payState);
        }


        Page<OrdersPurchase> page = ordersPurchaseService.page(new Page<>(currentPage, pageSize), wrapper);

        page.getRecords().forEach(order -> {

//            String purchaseRukuType = OrderPurchaseState.getPurchaseRukuState(order);

            String purchaseYsState = "未验收";
            if (StrUtil.isEmptyIfStr(order.getConvertNextOrderTime())){
                //1.查看是否验收开了呢
                if (StrUtil.isEmptyIfStr(order.getYsTime())){
                    //2.查看是否是部分验收呢
                    long count_ys_item = orderItemPurchaseService.count(new LambdaQueryWrapper<OrderItemPurchase>()
                            .eq(OrderItemPurchase::getOrderId, order.getId())
                            .isNotNull(OrderItemPurchase::getYsTime));
                    if (count_ys_item > 0){
                        purchaseYsState = "部分验收";
                    }
                }else{
                    purchaseYsState = "已验收";
                }
            }else{
                purchaseYsState = "已入库";
            }

            order.setPurchaseState(purchaseYsState);


            //1.需要设置来源单据号
            String orderSaleCodes = ordersPurchaseService.getFromOrderCodes(order);
            order.setFromCodes(orderSaleCodes);
        });
        return Result.success(page);
    }


    //手动录入验收单
    @PostMapping("/updateYsOrderPc")
    @Transactional(rollbackFor = Exception.class)
    public Result updateYsOrderPc(@RequestBody OrdersPurchase order) {
        //1.直送的--可以总部录入------代送的--总部不可手动录入
        //1.电子秤称重的--也可以手动录入进行修改的
        //2.只要没入库--可多次修改

        String hms = DateUtils.get_hms2();
        order.setYsTime(hms);
        List<OrderItemPurchase> list_items = order.getList_items();
        list_items.forEach(item ->{
            item.setYsTime(hms);
            item.setYsType(YsType.SHOUDONG);
        });
        ordersPurchaseService.updateById(order);
        orderItemPurchaseService.updateBatchById(list_items);



        //生成对账单
        OrderReconcile orderReconcile = orderReconcileService.generateReconcileByOrderPurchaseYs(order, list_items, BillType.ZB2SUPPLIER);
        //进行反写
        //4.给验收单反写对账单id
        boolean update2 = ordersPurchaseService.lambdaUpdate()
                .eq(OrdersPurchase::getId, order.getId())
                .set(OrdersPurchase::getOrderReconcileId, orderReconcile.getId())
                .update();
        return Result.success();
    }
}


























