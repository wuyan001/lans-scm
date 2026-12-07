package com.lans.scm.controller.mobile.xcx.chart;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.OrderItem;
import com.lans.scm.common.OrderType;
import com.lans.scm.json.mobile.xcx.DayChartPojo;
import com.lans.scm.json.mobile.xcx.GoodsChartBean;
import com.lans.scm.service.OrderItemService;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("xcx/mdgoodschart")
public class MdGoodsChartController {
    @Autowired
    OrderItemService orderItemService;


    @GetMapping(value = "queryGoodsList")
    public Result queryGoodsList(String startTime, String endTime, int mdId) {
        DayChartPojo<GoodsChartBean> pojo = new DayChartPojo<GoodsChartBean>();
        BigDecimal bg_order_sum_day = new BigDecimal("0");
        BigDecimal bg_actual_sum_day = new BigDecimal("0");


        //1.计算两个日期相隔多少天
        LocalDate startTime_l = LocalDate.parse(startTime);
        LocalDate endTime_l = LocalDate.parse(endTime);
        long daysBetween = ChronoUnit.DAYS.between(startTime_l, endTime_l) + 1; //这里需要的是跨度

//        List<GoodsChartBean> list_result = new ArrayList<>();

        //2.从验收单中获取信息-----那么就必须得关单才可以---关单(将一个门店店订单以供应商角度拆分为多个单据)
        LambdaQueryWrapper<OrderItem> eq = new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getMdId, mdId)
                .eq(OrderItem::getOrderType, OrderType.YS);
        if (startTime.equals(endTime)) { //同一天时候
            eq.like(OrderItem::getPlainTime, startTime);
        } else {
            String endTime2 = endTime+" 23:59:59";
            eq.ge(OrderItem::getPlainTime, startTime)
                    .le(OrderItem::getPlainTime, endTime2);
        }
        List<OrderItem> list = orderItemService.list(eq);


        Map<Integer, List<OrderItem>> map_goodsId_items = list.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));
//        map_goodsId_items.forEach((goodsId, list_order_items) -> {
        for (List<OrderItem> list_order_items : map_goodsId_items.values()) {

            OrderItem orderItem = list_order_items.get(0);
            GoodsChartBean bean = new GoodsChartBean();
            bean.setGoodsName(orderItem.getGoodsName());
            bean.setGoodsSpec(orderItem.getGoodsSpec());
            bean.setYsUnit(orderItem.getUnitWeight());//验收单位
            bean.setOrderUnit(orderItem.getUnit());//订货单位
            bean.setGoodsId(orderItem.getGoodsId());
            //.订单量
            BigDecimal bg_order_count = new BigDecimal("0");
            //订单金额
            BigDecimal bg_order_amount = new BigDecimal("0");
            //实收量
            BigDecimal bg_actual_count = new BigDecimal("0");
            //实收金额
            BigDecimal bg_actual_amount = new BigDecimal("0");

            for (OrderItem item : list_order_items) {
                //订单量
                BigDecimal bg_item_orercount = new BigDecimal(item.getOrderCount()).multiply(item.getRatio());

                bg_order_count = bg_order_count.add(bg_item_orercount).setScale(1, RoundingMode.HALF_UP);
                //订单金额
                if (!StrUtil.isEmptyIfStr(item.getGoodsPrice())) {
                    BigDecimal bg_ordercount_sum = bg_item_orercount.multiply(new BigDecimal(item.getGoodsPrice())).setScale(1, RoundingMode.HALF_UP);
                    bg_order_amount = bg_order_amount.add(bg_ordercount_sum);
                }
                //实收量
                if (!StrUtil.isEmptyIfStr(item.getActualCount())) {
                    bg_actual_count = bg_actual_count.add(new BigDecimal(item.getActualCount())).setScale(2, RoundingMode.HALF_UP);


                    if (!StrUtil.isEmptyIfStr(item.getActualPrice())) {
                        BigDecimal bg_actualcount_sum = new BigDecimal(item.getActualCount()).multiply(new BigDecimal(item.getActualPrice())).setScale(1, RoundingMode.HALF_UP);
                        bg_actual_amount = bg_actual_amount.add(bg_actualcount_sum);
                    }

                }
            }
            //总报表金额
            bg_order_sum_day = bg_order_sum_day.add(bg_order_amount).setScale(1, RoundingMode.HALF_UP);
            bg_actual_sum_day = bg_actual_sum_day.add(bg_actual_amount).setScale(1, RoundingMode.HALF_UP);

            BigDecimal bg_jfRate = bg_actual_count.divide(bg_order_count, 2, RoundingMode.HALF_UP);
            bean.setJfRate(bg_jfRate.toPlainString());//交付率
            bean.setOrderCount(bg_order_count.toPlainString());
            bean.setActualCount(bg_actual_count.toPlainString());
            bean.setOrderAmount(bg_order_amount.toPlainString());
            bean.setActualAmount(bg_actual_amount.toPlainString());
            bean.setDhCount(list_order_items.size() + "");//订货次数
//            BigDecimal bg_dhRate = new BigDecimal(list_order_items.size()+"").divide(new BigDecimal(daysBetween+""),2, RoundingMode.HALF_UP);
//            bean.setDhRate(bg_dhRate.toPlainString());//订货率
//            list_result.add(bean);
            pojo.getList().add(bean);
        }
        //总金额
        pojo.setOrderSum(bg_order_sum_day.toPlainString());
        pojo.setActualSum(bg_actual_sum_day.toPlainString());
        //品种数
        pojo.setPzCount(map_goodsId_items.size()+"");
        //缺货数
        pojo.setQhCount(list.stream().filter(item -> StrUtil.isEmptyIfStr(item.getActualCount())).count()+"");

        return Result.success(pojo);
    }
}
