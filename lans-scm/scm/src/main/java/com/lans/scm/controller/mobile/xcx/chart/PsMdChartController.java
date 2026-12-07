package com.lans.scm.controller.mobile.xcx.chart;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.Dept;
import com.lans.scm.bean.OrderItem;
import com.lans.scm.common.OrderType;
import com.lans.scm.json.mobile.xcx.MdChartBean;
import com.lans.scm.service.DeptService;
import com.lans.scm.service.OrderItemService;
import com.lans.scm.service.SupplierService;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("xcx/psmdchart")
public class PsMdChartController {
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    DeptService deptService;


    @GetMapping(value = "queryMdList")
    public Result queryMdList(String startTime, String endTime, int supplierId) {
        //1.计算两个日期相隔多少天
        LocalDate startTime_l = LocalDate.parse(startTime);
        LocalDate endTime_l = LocalDate.parse(endTime);
        long daysBetween = ChronoUnit.DAYS.between(startTime_l, endTime_l) + 1; //这里需要的是跨度

        List<MdChartBean> list_result = new ArrayList<>();

        //2.从验收单中获取信息-----那么就必须得关单才可以---关单(将一个门店店订单以供应商角度拆分为多个单据)
        LambdaQueryWrapper<OrderItem> eq = new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getSupplierId, supplierId)
                .eq(OrderItem::getOrderType, OrderType.YS);
        if (startTime.equals(endTime)) { //同一天时候
            eq.like(OrderItem::getPlainTime, startTime);
        } else {
            String endTime2 = endTime+" 23:59:59";
            eq.ge(OrderItem::getPlainTime, startTime)
                    .le(OrderItem::getPlainTime, endTime2);
        }
        List<OrderItem> list = orderItemService.list(eq);


        Map<Integer, List<OrderItem>> map_mdId_items = list.stream().collect(Collectors.groupingBy(OrderItem::getMdId));
        map_mdId_items.forEach((mdId, list_order_items) -> {
            OrderItem orderItem = list_order_items.get(0);
            MdChartBean bean = new MdChartBean();
            bean.setMdId(orderItem.getMdId());
//            Supplier supplier = supplierService.getById(orderItem.getSupplierId());
            Dept dept = deptService.getById(mdId);
            if (dept !=null){
                bean.setMdName(dept.getDeptName());
            }
            //订单金额
            BigDecimal bg_order_amount = new BigDecimal("0");
            //实收金额
            BigDecimal bg_actual_amount = new BigDecimal("0");

//            int count_qh = 0 ;
            for (OrderItem item : list_order_items) {
                //订单量
                BigDecimal bg_order_count = new BigDecimal(item.getOrderCount()).multiply(item.getRatio());


                //订单金额
                BigDecimal bg_ordercount_sum = bg_order_count.multiply(new BigDecimal(item.getGoodsPrice())).setScale(1, RoundingMode.HALF_UP);
                bg_order_amount = bg_order_amount.add(bg_ordercount_sum);

                //实收金额
                if (!StrUtil.isEmptyIfStr(item.getActualCount())  ) {
                    if (!StrUtil.isEmptyIfStr(item.getActualPrice())){
                        BigDecimal bg_actualcount_sum = new BigDecimal(item.getActualCount()).multiply(new BigDecimal(item.getActualPrice())).setScale(1, RoundingMode.HALF_UP);
                        bg_actual_amount = bg_actual_amount.add(bg_actualcount_sum);
                    }
                }else{
//                    count_qh++;
                }
            }
                //履约率
            if (bg_order_amount.doubleValue() == 0){
                bean.setJfRate("0");
            }else{
                BigDecimal bg_lyRate = bg_actual_amount.divide(bg_order_amount, 2, RoundingMode.HALF_UP);
                bean.setJfRate(bg_lyRate.toPlainString());
            }
            bean.setOrderAmount(bg_order_amount.toPlainString());
            bean.setActualAmount(bg_actual_amount.toPlainString());
            //订货次数----有多少张单子
            long count_dh = list_order_items.stream().map(OrderItem::getOrderId).distinct().count();
            bean.setDhCount(count_dh + "");
            //订货品种次数---有多少品种
            long count_pz = list_order_items.stream().map(OrderItem::getGoodsId).distinct().count();
            bean.setPzCount(count_pz+"");
//            bean.setQhCount(count_qh);
            list_result.add(bean);
        });


        return Result.success(list_result);
    }
}
