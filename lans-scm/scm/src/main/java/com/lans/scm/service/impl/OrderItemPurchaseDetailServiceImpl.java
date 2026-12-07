package com.lans.scm.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.*;
import com.lans.scm.common.BillType;
import com.lans.scm.service.*;
import com.lans.scm.mapper.OrderItemPurchaseDetailMapper;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * @author lsg
 * @description 针对表【order_item_purchase_detail】的数据库操作Service实现
 * @createDate 2026-07-29 10:57:17
 */
@Service
public class OrderItemPurchaseDetailServiceImpl extends ServiceImpl<OrderItemPurchaseDetailMapper, OrderItemPurchaseDetail>
        implements OrderItemPurchaseDetailService {
    @Autowired
    OrderItemPurchaseService orderItemPurchaseService;
    @Autowired
    OrdersPurchaseService ordersPurchaseService;
    @Autowired
    OrderReconcileService orderReconcileService;

    @Override
    @Transactional
    public Result reversePurchaseItemDetail(OrderItem item) {
        String curr_date_time = DateUtils.get_hms2();

        OrderItemPurchaseDetail orderItemPurchaseDetail = getOneOpt(new LambdaQueryWrapper<OrderItemPurchaseDetail>().eq(OrderItemPurchaseDetail::getOrderItemId, item.getId())).orElse(null);
        if (orderItemPurchaseDetail == null) {
            return Result.error("总部验收单未生成:" + item.getGoodsName() + ",请联系总部");
        } else {
            //1.总部采购详单的detail---进行反写
//            BigDecimal actual_sum = new BigDecimal(item.getActualCount()).multiply(new BigDecimal(item.getActualPrice()));
            boolean update = lambdaUpdate()
                    .eq(OrderItemPurchaseDetail::getOrderItemId, item.getId())
                    .set(OrderItemPurchaseDetail::getMdYsCount, item.getActualCount())
                    .set(OrderItemPurchaseDetail::getMdYsPrice, item.getActualPrice())
//                    .set(OrderItemPurchaseDetail::getMdYsSum, item.getActualSum())
//                    .set(OrderItemPurchaseDetail::getMdYsSum, actual_sum)
                    .set(OrderItemPurchaseDetail::getMdYsSum, item.getMoney())
                    .set(OrderItemPurchaseDetail::getYsTime, curr_date_time).update();

            //2.获取门店此详单对应的总部采购验收详单
            OrderItemPurchase order_item_purchase = orderItemPurchaseService.getById(orderItemPurchaseDetail.getItemPurchaseId());
            //3.给总部采购详单进行反写
            List<OrderItemPurchaseDetail> list_item_detail = lambdaQuery()
                    .eq(OrderItemPurchaseDetail::getItemPurchaseId, orderItemPurchaseDetail.getItemPurchaseId())
                    .list();

            boolean isAllMdYs = true;
            BigDecimal md_ys_sum = BigDecimal.ZERO;
            BigDecimal md_ys_count = BigDecimal.ZERO;
            for (OrderItemPurchaseDetail detail : list_item_detail) {
                if (StrUtil.isEmptyIfStr(detail.getYsTime())) {
                    isAllMdYs = false;
                }
                md_ys_count = md_ys_count.add(detail.getMdYsCount());
//                md_ys_sum = md_ys_sum.add(detail.getMdYsSum());
            }

            //进行反写---时间
            if (isAllMdYs) {
                order_item_purchase.setYsTime(curr_date_time);
            }
            order_item_purchase.setYsCount(md_ys_count);
            //价格用总部的价格--不用门店验收时填写的价格

            BigDecimal sum_ys = md_ys_count.multiply(order_item_purchase.getPrice());
            order_item_purchase.setYsSum(sum_ys);
//            order_item_purchase.setYsSum(md_ys_sum);
//            BigDecimal price_average = md_ys_sum.divide(md_ys_count, 2, RoundingMode.HALF_UP);
            order_item_purchase.setYsPrice(order_item_purchase.getPrice());//价格还是用总部与供应商之间的价格

            //4.给采购验收详单进行反写
            boolean update1 = orderItemPurchaseService.lambdaUpdate()
                    .eq(OrderItemPurchase::getId, order_item_purchase.getId())
                    .set(OrderItemPurchase::getYsCount, md_ys_count)
                    .set(OrderItemPurchase::getYsSum, sum_ys)
//                    .set(OrderItemPurchase::getYsSum, md_ys_sum)
//                    .set(OrderItemPurchase::getYsPrice, price_average)
                    .set(OrderItemPurchase::getYsPrice, order_item_purchase.getPrice())
                    .set(OrderItemPurchase::getYsTime, order_item_purchase.getYsTime())
                    .update();
            //5.查看采购验收单是否需要反写
            if (isAllMdYs) {

                List<OrderItemPurchase> list_item_purchases = orderItemPurchaseService.lambdaQuery()
                        .eq(OrderItemPurchase::getOrderId, order_item_purchase.getOrderId())
                        .list();
                //a.找到对应的采购验收单
                OrdersPurchase order_purchase = ordersPurchaseService.getById(order_item_purchase.getOrderId());

                //b.验收数量--需要进行更新
                int count_ys = 0;
                BigDecimal sum_ys_order = BigDecimal.ZERO;
                boolean isAllItemYs = true;
                for (OrderItemPurchase itemPurchase : list_item_purchases) {
                    if (!StrUtil.isEmptyIfStr(itemPurchase.getYsTime())) {
                        count_ys++;
                    } else {
                        isAllItemYs = false;
                    }
                    sum_ys_order = sum_ys_order.add(itemPurchase.getYsSum());
                }

                //c.进行更新
                order_purchase.setYsSum(sum_ys_order);
                order_purchase.setYsCount(count_ys);
                if (isAllItemYs) {
                    order_purchase.setYsTime(curr_date_time);
                }

                ordersPurchaseService.lambdaUpdate()
                        .eq(OrdersPurchase::getId, order_purchase.getId())
                        .set(OrdersPurchase::getYsCount, order_purchase.getYsCount())
                        .set(OrdersPurchase::getYsSum, order_purchase.getYsSum())
                        .set(OrdersPurchase::getYsTime, order_purchase.getYsTime())
                        .update();

                //6.自动生成对账单
                if (isAllItemYs) {
                    OrderReconcile orderReconcile = orderReconcileService.generateReconcileByOrderPurchaseYs(order_purchase, list_item_purchases, BillType.ZB2SUPPLIER);
                    //4.给验收单反写对账单id
                    boolean update2 = ordersPurchaseService.lambdaUpdate()
                            .eq(OrdersPurchase::getId, order_purchase.getId())
                            .set(OrdersPurchase::getOrderReconcileId, orderReconcile.getId())
                            .update();
//                    Dept dept_pszx = deptService.getPszxDept(order_purchase.getEnterpriseId());
//                    OrderReconcile order_reconcile = new OrderReconcile();
//                    order_reconcile.setOrderPurchaseYsId(order_purchase.getId());
//                    order_reconcile.setYsTime(order_purchase.getYsTime());
//                    order_reconcile.setYsMoney(order_purchase.getYsSum());
//                    order_reconcile.setBillType(BillType.ZB2SUPPLIER);
//                    order_reconcile.setCount(order_purchase.getCount());
//                    order_reconcile.setReconcileProjectId(order_purchase.getId());
//                    order_reconcile.setZbDeptId(dept_pszx.getId());
//                    order_reconcile.setSupplierId(order_purchase.getSupplierId());
//                    order_reconcile.setEnterpriseId(order_purchase.getEnterpriseId());
//                    order_reconcile.setSupplierName(order_purchase.getSupplierName());
//                    order_reconcile.setOrderYsCode(order_purchase.getCode());
//                    order_reconcile.setCode("RCO-"+ DateUtils.get_hms());
//                    orderReconcileService.save(order_reconcile);
//                    //生成对账详单
//                    for (OrderItemPurchase item_ys_purchase : list_item_purchases) {
//                        OrderItemReconcile item_reconcile = new OrderItemReconcile();
//                        item_reconcile.setYsPurchaseItemId(item_ys_purchase.getId());
//                        item_reconcile.setOrderPurchaseId(order_purchase.getId());
//                        item_reconcile.setOrderId(order_reconcile.getId());
////                        item_reconcile.setOrderYsId(order_purchase_ys.getId());
//                        item_reconcile.setBillType(BillType.ZB2SUPPLIER);
//
//
//                        item_reconcile.setGoodsId(item_ys_purchase.getGoodsId());
//                        item_reconcile.setGoodsName(item_ys_purchase.getGoodsName());
//                        item_reconcile.setGoodsSpec(item_ys_purchase.getSpec());
//                        item_reconcile.setGoodsUnit(item_ys_purchase.getUnit());
//                        item_reconcile.setOrderCount(item_ys_purchase.getPurchaseCount()); //使用采购量
//                        item_reconcile.setYsCount(item_ys_purchase.getYsCount());
//                        item_reconcile.setYsPrice(item_ys_purchase.getYsPrice());
//                        item_reconcile.setYsMoney(item_ys_purchase.getYsSum());
//                        item_reconcile.setSupplierId(order_purchase.getSupplierId());
//
//
//                        orderItemReconcileService.save(item_reconcile);
//                    }
//
//                    //4.给验收单反写对账单id
//                    boolean update2 = ordersPurchaseService.lambdaUpdate()
//                            .eq(OrdersPurchase::getId, order_purchase.getId())
//                            .set(OrdersPurchase::getOrderReconcileId, order_reconcile.getId())
//                            .update();


                }

            }
        }

        return Result.success();
    }
}




