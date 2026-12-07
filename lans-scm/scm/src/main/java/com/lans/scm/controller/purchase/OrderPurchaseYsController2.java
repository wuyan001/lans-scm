package com.lans.scm.controller.purchase;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.Dept;
import com.lans.scm.bean.OrderItemPurchase;
import com.lans.scm.bean.OrderItemSale;
import com.lans.scm.bean.OrdersPurchase;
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

@RequestMapping("/orderPurchaseYs2")
@RestController
public class OrderPurchaseYsController2 {

    @Autowired
    OrdersPurchaseService ordersPurchaseService;

    @Autowired
    OrderItemPurchaseService orderItemPurchaseService;
    @Autowired
    DeptService deptService;
    @Autowired
    private OrderItemSaleService orderItemSaleService;
    @Autowired
    OrderItemService orderItemService;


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


                //1.给各门店生成采购验收单----一个供应商对应一个门店订单
                if (!StrUtil.isEmptyIfStr(item.getOrderItemSaleIds())){
                    List<Long> list_order_item_sale_ids = Arrays.stream(item.getOrderItemSaleIds().split(",")).map(Long::parseLong).toList();
                    for (Long orderItemSaleId : list_order_item_sale_ids) {
                        OrderItemSale itemSale = orderItemSaleService.getById(orderItemSaleId);
                        //1.生成门店采购详单
                        OrderItemPurchase item_ys_md = new OrderItemPurchase();
                        BeanUtils.copyProperties(item, item_ys_md, "id");//进行拷贝
                        item_ys_md.setPids(item_ys.getId()+"");
//                        item_ys_md.setFromMdOrderItemId(itemSale.getFromOrderItemId());//关联门店原始单
                        item_ys_md.setFromMdOrderItemIds(itemSale.getFromOrderItemId()+"");
                        item_ys_md.setOrderItemSaleIds(itemSale.getId()+"");//关联销售单
                        item_ys_md.setOrderSaleIds(itemSale.getOrderId()+"");//关联销售单
                        item_ys_md.setSum(itemSale.getItemSum());//金额
                        item_ys_md.setType(PurchaseType.ys);
                        item_ys_md.setOrderItemSaleIdsZy(null);//门店端不需要这个
                        item_ys_md.setPurchaseCount(itemSale.getOrderCount());//同步数量
                        item_ys_md.setRequireCount(itemSale.getOrderCount());
                        item_ys_md.setZyCount(itemSale.getOrderCount());
                        item_ys_md.setRelationId(item_ys.getId());//对应总部采购详单的id
                        //2.存到map中
                        if (map_mdId_listOrderItemPurchase.containsKey(itemSale.getMdId())){
                            List<OrderItemPurchase> list_md_items = map_mdId_listOrderItemPurchase.get(itemSale.getMdId());
                            list_md_items.add(item_ys_md);
                        }else{
                            List<OrderItemPurchase> list_md_items = new java.util.ArrayList<>();
                            list_md_items.add(item_ys_md);
                            map_mdId_listOrderItemPurchase.put(itemSale.getMdId(), list_md_items);
                        }
                    }
                }

                //3.给门店新增采购验收单
                map_mdId_listOrderItemPurchase.forEach((mdId, list_md_items) -> {
                    //2.拷贝---生成采购验收单
                    OrdersPurchase order_ys_md = new OrdersPurchase();

                    BeanUtils.copyProperties(order, order_ys_md, "id");
                    order_ys_md.setPids(order_ys.getId() + "");//理应:一一对应
                    order_ys_md.setRelationId(order_ys.getId());//理应:一一对应
                    order_ys_md.setCode("CGYSDM" + DateUtils.get_hms() + order.getSupplierId());
                    order_ys_md.setType(PurchaseType.ys);
//                    order_ys_md.setYsDeptId(mdId);

                    String orderSaleIds = list_md_items.get(0).getOrderSaleIds();
                    order_ys_md.setOrderSaleIds(orderSaleIds);//关联销售订单


                    //3.保存总部采购验收单
                    //计算金额
                    BigDecimal sum_order = list_md_items.stream().map(OrderItemPurchase::getSum).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
                    order_ys_md.setSum(sum_order);
                    ordersPurchaseService.save(order_ys_md);
                    for (OrderItemPurchase item_purchase_md : list_md_items) {
                        item_purchase_md.setOrderId(order_ys_md.getId());
                    }
                    orderItemPurchaseService.saveBatch(list_md_items);

                });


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
    public Result list(int currentPage, int pageSize, LocalDate startDate, LocalDate endDate, int purchaseType) {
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
        order.getList_items().forEach(item ->{
            item.setYsTime(hms);
            item.setYsType(YsType.SHOUDONG);
        });
        ordersPurchaseService.updateById(order);
        orderItemPurchaseService.updateBatchById(order.getList_items());
        return Result.success();
    }
}


























