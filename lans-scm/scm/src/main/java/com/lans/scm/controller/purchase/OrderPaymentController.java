package com.lans.scm.controller.purchase;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.PayState;
import com.lans.scm.common.PurchaseType;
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
import java.util.*;
import java.util.stream.Collectors;

/**
 * 付款单:创建付款单(付款集合单+付款单)、付款单信息、付款单列表
 * 全部付款相关接口集中在此控制器
 */
@RestController
@RequestMapping("/orderPayment")
public class OrderPaymentController {

    @Autowired
    OrdersPaymentCollService ordersPaymentCollService;
    @Autowired
    OrdersPaymentService ordersPaymentService;
    @Autowired
    OrderItemPaymentService orderItemPaymentService;
    @Autowired
    OrdersPurchaseService ordersPurchaseService;
    @Autowired
    OrderItemPurchaseService orderItemPurchaseService;

    /**
     * 创建付款单页面----上方验收单列表
     */
    @GetMapping("/getYsOrders")
    public Result getYsOrders(String orderIds) {
        List<Long> list_ids = LansTools.toLongIds(orderIds);
        if (list_ids.isEmpty()) {
            return Result.error("请选择采购验收单");
        }
        List<OrdersPurchase> list = ordersPurchaseService.lambdaQuery()
                .in(OrdersPurchase::getId, list_ids)
                .eq(OrdersPurchase::getType, PurchaseType.ys)
                .orderByAsc(OrdersPurchase::getId)
                .list();
        list.forEach(order -> order.setPurchaseState(getYsState(order)));
        return Result.success(list);
    }

    /**
     * 创建付款单页面----下方验收明细(一条验收详单一行,不合并)
     */
    @GetMapping("/getYsItems")
    public Result getYsItems(String orderIds) {
        List<Long> list_ids = LansTools.toLongIds(orderIds);
        if (list_ids.isEmpty()) {
            return Result.success(new ArrayList<OrderItemPurchase>());
        }
        List<OrderItemPurchase> list_items = orderItemPurchaseService.lambdaQuery()
                .in(OrderItemPurchase::getOrderId, list_ids)
                .orderByAsc(OrderItemPurchase::getOrderId)
                .orderByAsc(OrderItemPurchase::getId)
                .list();
        return Result.success(list_items);
    }

    /**
     * 确认付款----同时创建付款集合单与付款单(验收单1:1),落库付款明细快照,
     * 并回写验收单、采购订单的付款状态
     */
    @PostMapping("/save")
    @Transactional(rollbackFor = Exception.class)
    public Result save(@RequestBody OrdersPayment payment) {
        //1.校验----全部校验通过前不做任何写操作
        List<OrdersPayment> list_rows = payment.getList_ys() == null ? new ArrayList<>() : payment.getList_ys();
        if (list_rows.isEmpty()) {
            return Result.error("请选择采购验收单");
        }
        LinkedHashSet<Long> set_ys_ids = new LinkedHashSet<>();
        for (OrdersPayment row : list_rows) {
            if (row.getOrderPurchaseYsId() == null) {
                return Result.error("采购验收单缺失,请刷新后重试");
            }
            if (!set_ys_ids.add(row.getOrderPurchaseYsId())) {
                return Result.error("采购验收单重复,请刷新后重试");
            }
            if (row.getPaySum() == null || row.getPaySum().compareTo(BigDecimal.ZERO) <= 0) {
                return Result.error("付款金额必须大于0");
            }
            if (row.getIsFinish() != 0 && row.getIsFinish() != 1) {
                return Result.error("是否完成付款参数错误");
            }
        }
        List<Long> list_ys_ids = new ArrayList<>(set_ys_ids);
        List<OrdersPurchase> list_ys_orders = ordersPurchaseService.lambdaQuery()
                .in(OrdersPurchase::getId, list_ys_ids)
                .eq(OrdersPurchase::getType, PurchaseType.ys)
                .list();
        if (list_ys_orders.isEmpty()) {
            return Result.error("采购验收单不存在,请刷新后重试");
        }
        if (list_ys_orders.size() != list_ys_ids.size()) {
            return Result.error("部分采购验收单不存在,请刷新后重试");
        }
        Map<Long, OrdersPurchase> map_ys = list_ys_orders.stream()
                .collect(Collectors.toMap(OrdersPurchase::getId, item -> item, (a, b) -> a));
        //逐行校验:已验收、非已付款、金额不超过剩余应付(本次付款金额与是否完成付款相互独立)
        for (OrdersPayment row : list_rows) {
            OrdersPurchase order_ys = map_ys.get(row.getOrderPurchaseYsId());
            String ys_code = StrUtil.isNotEmpty(order_ys.getCode()) ? order_ys.getCode() : String.valueOf(order_ys.getId());
            if (StrUtil.isEmptyIfStr(order_ys.getYsTime())) {
                return Result.error(ys_code + "未验收,不可付款");
            }
            if (order_ys.getPayState() == PayState.PAID) {
                return Result.error(ys_code + "已付款,不可重复付款");
            }
            BigDecimal ys_sum = order_ys.getYsSum() == null ? BigDecimal.ZERO : order_ys.getYsSum();
            BigDecimal paid_sum = order_ys.getPaidSum() == null ? BigDecimal.ZERO : order_ys.getPaidSum();
            BigDecimal rest_sum = ys_sum.subtract(paid_sum);
            if (row.getPaySum().compareTo(rest_sum) > 0) {
                return Result.error(ys_code + "付款金额大于剩余应付金额");
            }
        }
        List<Integer> list_supplier_ids = list_ys_orders.stream()
                .map(OrdersPurchase::getSupplierId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (list_supplier_ids.size() > 1) {
            return Result.error("请选择同一供应商的采购验收单");
        }
        if (list_supplier_ids.isEmpty()) {
            return Result.error("采购验收单缺少供应商,不可付款");
        }

        OrdersPurchase order_first = list_ys_orders.get(0);
        int enterpriseId = LansTools.getEnterPriseId();
        String pay_time = DateUtils.get_hms2();

        //2.采购订单id----验收单与采购订单一一对应(relationId),缺失时用pids兜底
        LinkedHashSet<Long> set_purchase_ids = new LinkedHashSet<>();
        for (OrdersPurchase order_ys : list_ys_orders) {
            Long purchaseId = getPurchaseId(order_ys);
            if (purchaseId != null) {
                set_purchase_ids.add(purchaseId);
            }
        }

        //3.汇总金额与品种数
        BigDecimal total_sum = BigDecimal.ZERO;
        BigDecimal total_pay_sum = BigDecimal.ZERO;
        int total_count = 0;
        for (OrdersPurchase order_ys : list_ys_orders) {
            if (order_ys.getYsSum() != null) {
                total_sum = total_sum.add(order_ys.getYsSum());
            }
            total_count = total_count + order_ys.getCount();
        }
        for (OrdersPayment row : list_rows) {
            total_pay_sum = total_pay_sum.add(row.getPaySum());
        }

        //4.付款集合单落库----记录时间、包含的采购验收单等
        OrdersPaymentColl order_coll = new OrdersPaymentColl();
        order_coll.setCode("FKJH" + DateUtils.get_hms() + order_first.getSupplierId());
        order_coll.setEnterpriseId(enterpriseId);
        order_coll.setSupplierId(order_first.getSupplierId());
        order_coll.setSupplierName(order_first.getSupplierName());
        order_coll.setOrderPurchaseYsIds(list_ys_ids.stream().map(String::valueOf).collect(Collectors.joining(",")));
        order_coll.setOrderPurchaseIds(set_purchase_ids.stream().map(String::valueOf).collect(Collectors.joining(",")));
        order_coll.setYsOrderCount(list_rows.size());
        order_coll.setCount(total_count);
        order_coll.setSum(total_sum);
        order_coll.setPaySum(total_pay_sum);
        order_coll.setPayTime(pay_time);
        if (StrUtil.isNotEmpty(payment.getPs())) {
            order_coll.setPs(payment.getPs());
        }
        ordersPaymentCollService.save(order_coll);

        //5.付款单落库----一个验收单对应一张付款单,外键collId关联付款集合单
        Map<Long, Long> map_ys_paymentId = new HashMap<>();
        List<OrdersPayment> list_payments = new ArrayList<>();
        int row_index = 0;
        for (OrdersPayment row : list_rows) {
            row_index++;
            OrdersPurchase order_ys = map_ys.get(row.getOrderPurchaseYsId());
            OrdersPayment order_payment = new OrdersPayment();
            order_payment.setCollId(order_coll.getId());
            order_payment.setCode("FKD" + DateUtils.get_hms() + order_first.getSupplierId() + row_index);
            order_payment.setEnterpriseId(enterpriseId);
            order_payment.setSupplierId(order_ys.getSupplierId());
            order_payment.setSupplierName(order_ys.getSupplierName());
            order_payment.setOrderPurchaseYsId(order_ys.getId());
            order_payment.setOrderPurchaseId(getPurchaseId(order_ys));
            order_payment.setYsCode(order_ys.getCode());
            order_payment.setYsSum(order_ys.getYsSum());
            order_payment.setPaySum(row.getPaySum());
            order_payment.setIsFinish(row.getIsFinish());
            //付款单备注:用户录入了行级备注就用行级备注,没录入就用付款集合单的备注
            String order_payment_ps = StrUtil.isNotEmpty(row.getPs()) ? row.getPs() : payment.getPs();
            if (StrUtil.isNotEmpty(order_payment_ps)) {
                order_payment.setPs(order_payment_ps);
            }
            order_payment.setPayTime(pay_time);
            ordersPaymentService.save(order_payment);
            map_ys_paymentId.put(order_ys.getId(), order_payment.getId());
            list_payments.add(order_payment);
        }

        //6.付款明细落库----验收明细快照,不记录付款金额(orderId指向本次该验收单对应的付款单)
        Map<Long, String> map_ys_code = list_ys_orders.stream()
                .filter(item -> item.getCode() != null)
                .collect(Collectors.toMap(OrdersPurchase::getId, OrdersPurchase::getCode, (a, b) -> a));
        List<OrderItemPurchase> list_ys_items = orderItemPurchaseService.lambdaQuery()
                .in(OrderItemPurchase::getOrderId, list_ys_ids)
                .orderByAsc(OrderItemPurchase::getOrderId)
                .orderByAsc(OrderItemPurchase::getId)
                .list();
        List<OrderItemPayment> list_items = new ArrayList<>();
        for (OrderItemPurchase item_ys : list_ys_items) {
            OrderItemPayment item_payment = new OrderItemPayment();
            item_payment.setOrderId(map_ys_paymentId.get(item_ys.getOrderId()));
            item_payment.setCollId(order_coll.getId());
            item_payment.setOrderPurchaseYsId(item_ys.getOrderId());
            OrdersPurchase order_ys = map_ys.get(item_ys.getOrderId());
            item_payment.setOrderPurchaseId(order_ys == null ? null : getPurchaseId(order_ys));
            item_payment.setYsItemId(item_ys.getId());
            item_payment.setYsCode(map_ys_code.get(item_ys.getOrderId()));
            item_payment.setGoodsId(item_ys.getGoodsId());
            item_payment.setGoodsName(item_ys.getGoodsName());
            item_payment.setSpec(item_ys.getSpec());
            item_payment.setUnit(item_ys.getUnit());
            item_payment.setYsCount(item_ys.getYsCount());
            item_payment.setYsPrice(item_ys.getYsPrice());
            item_payment.setYsSum(item_ys.getYsSum());
            item_payment.setSupplierId(item_ys.getSupplierId());
            item_payment.setEnterpriseId(enterpriseId);
            list_items.add(item_payment);
        }
        if (!list_items.isEmpty()) {
            orderItemPaymentService.saveBatch(list_items);
        }

        //7.回写采购验收单----累计已付金额 + 付款状态(勾选完成付款=已付款,未勾选且已付款=部分付款)
        for (OrdersPayment row : list_rows) {
            OrdersPurchase order_ys = map_ys.get(row.getOrderPurchaseYsId());
            BigDecimal paid_sum = order_ys.getPaidSum() == null ? BigDecimal.ZERO : order_ys.getPaidSum();
            BigDecimal new_paid_sum = paid_sum.add(row.getPaySum());
            int pay_state = row.getIsFinish() == 1 ? PayState.PAID : PayState.PART;
            ordersPurchaseService.lambdaUpdate()
                    .set(OrdersPurchase::getPaidSum, new_paid_sum)
                    .set(OrdersPurchase::getPayState, pay_state)
                    .eq(OrdersPurchase::getId, order_ys.getId())
                    .update();
        }

        //8.回写采购订单----按其下全部采购验收单汇总付款状态
        for (Long purchaseId : set_purchase_ids) {
            refreshPurchasePayState(purchaseId);
        }
        return Result.success(order_coll);
    }

    /**
     * 采购验收单付款记录----用于付款记录弹窗(多次付款时展示每次付款信息)
     */
    @GetMapping("/getYsPaymentHistory")
    public Result getYsPaymentHistory(long orderYsId) {
        List<OrdersPayment> list = ordersPaymentService.lambdaQuery()
                .eq(OrdersPayment::getOrderPurchaseYsId, orderYsId)
                .orderByDesc(OrdersPayment::getCreateTime)
                .orderByDesc(OrdersPayment::getId)
                .list();
        return Result.success(list);
    }

    /**
     * 付款单信息页----付款集合单 + 付款单列表 + 付款明细
     * collId优先;不传时按采购验收单ids取最近一次付款所属的付款集合单
     */
    @GetMapping("/getDetail")
    public Result getDetail(String orderYsIds, Long collId) {
        OrdersPaymentColl order_coll = null;
        if (collId != null && collId > 0) {
            order_coll = ordersPaymentCollService.getById(collId);
        }
        if (order_coll == null) {
            List<Long> list_ys_ids = LansTools.toLongIds(orderYsIds);
            if (list_ys_ids.isEmpty()) {
                return Result.error("付款单不存在");
            }
            OrdersPayment last_payment = ordersPaymentService.lambdaQuery()
                    .in(OrdersPayment::getOrderPurchaseYsId, list_ys_ids)
                    .orderByDesc(OrdersPayment::getId)
                    .last("limit 1")
                    .one();
            if (last_payment != null && last_payment.getCollId() != null) {
                order_coll = ordersPaymentCollService.getById(last_payment.getCollId());
            }
        }
        if (order_coll == null) {
            return Result.error("付款单不存在");
        }
        order_coll.setList_payments(ordersPaymentService.lambdaQuery()
                .eq(OrdersPayment::getCollId, order_coll.getId())
                .orderByAsc(OrdersPayment::getOrderPurchaseYsId)
                .orderByAsc(OrdersPayment::getId)
                .list());
        order_coll.setList_items(orderItemPaymentService.lambdaQuery()
                .eq(OrderItemPayment::getCollId, order_coll.getId())
                .orderByAsc(OrderItemPayment::getOrderPurchaseYsId)
                .orderByAsc(OrderItemPayment::getId)
                .list());
        return Result.success(order_coll);
    }

    /**
     * 付款单列表----显示付款集合单
     */
    @GetMapping("/list")
    public Result list(@DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
                       @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
                       int currentPage, int pageSize, String supplierName) {
        LambdaQueryWrapper<OrdersPaymentColl> wrapper = new LambdaQueryWrapper<OrdersPaymentColl>()
                .eq(OrdersPaymentColl::getEnterpriseId, LansTools.getEnterPriseId())
                .between(OrdersPaymentColl::getCreateTime, startDate, endDate.plusDays(1))
                .orderByDesc(OrdersPaymentColl::getCreateTime);
        if (StrUtil.isNotEmpty(supplierName)) {
            wrapper.like(OrdersPaymentColl::getSupplierName, supplierName);
        }
        Page<OrdersPaymentColl> page = ordersPaymentCollService.page(new Page<>(currentPage, pageSize), wrapper);
        return Result.success(page);
    }

    /**
     * 验收单关联的采购订单id----优先relationId,缺失时用pids兜底
     */
    private Long getPurchaseId(OrdersPurchase order_ys) {
        Long purchaseId = order_ys.getRelationId();
        if (purchaseId == null && StrUtil.isNotEmpty(order_ys.getPids())) {
            List<Long> list_pids = LansTools.toLongIds(order_ys.getPids());
            if (!list_pids.isEmpty()) {
                purchaseId = list_pids.get(0);
            }
        }
        return purchaseId;
    }

    /**
     * 采购订单付款状态----按其下全部采购验收单汇总:全部已付款=已付款,任一有付款=部分付款,否则未付款
     */
    private void refreshPurchasePayState(Long purchaseId) {
        if (purchaseId == null) {
            return;
        }
        List<OrdersPurchase> list_ys_all = ordersPurchaseService.lambdaQuery()
                .eq(OrdersPurchase::getType, PurchaseType.ys)
                .and(w -> w.eq(OrdersPurchase::getRelationId, purchaseId)
                        .or().apply("find_in_set({0}, pids)", purchaseId))
                .list();
        int pay_state = PayState.UNPAID;
        if (!list_ys_all.isEmpty()) {
            boolean all_paid = true;
            boolean any_paid = false;
            for (OrdersPurchase order_ys : list_ys_all) {
                if (order_ys.getPayState() != PayState.PAID) {
                    all_paid = false;
                }
                if (order_ys.getPayState() > PayState.UNPAID
                        || (order_ys.getPaidSum() != null && order_ys.getPaidSum().compareTo(BigDecimal.ZERO) > 0)) {
                    any_paid = true;
                }
            }
            if (all_paid) {
                pay_state = PayState.PAID;
            } else if (any_paid) {
                pay_state = PayState.PART;
            }
        }
        ordersPurchaseService.lambdaUpdate()
                .set(OrdersPurchase::getPayState, pay_state)
                .eq(OrdersPurchase::getId, purchaseId)
                .update();
    }

    /**
     * 采购验收单状态----与采购验收单列表口径一致
     */
    private String getYsState(OrdersPurchase order) {
        if (!StrUtil.isEmptyIfStr(order.getConvertNextOrderTime())) {
            return "已入库";
        }
        if (!StrUtil.isEmptyIfStr(order.getYsTime())) {
            return "已验收";
        }
        long count_ys_item = orderItemPurchaseService.count(new LambdaQueryWrapper<OrderItemPurchase>()
                .eq(OrderItemPurchase::getOrderId, order.getId())
                .isNotNull(OrderItemPurchase::getYsTime));
        return count_ys_item > 0 ? "部分验收" : "未验收";
    }
}
