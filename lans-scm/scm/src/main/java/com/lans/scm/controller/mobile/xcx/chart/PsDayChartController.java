package com.lans.scm.controller.mobile.xcx.chart;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.OrderItem;
import com.lans.scm.common.OrderType;
import com.lans.scm.json.mobile.xcx.DayChartPojo;
import com.lans.scm.service.OrderItemService;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("xcx/pschart")
public class PsDayChartController {
    @Autowired
    private OrderItemService orderItemService;
    @RequestMapping("/queryPsTodayChart")
    public Result queryPsTodayChart(int supplierId, String plainTime) {

        DayChartPojo<OrderItem> pojo = new DayChartPojo<OrderItem>();


        List<OrderItem> list = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getSupplierId, supplierId) //配送中心id
                .like(OrderItem::getPlainTime, plainTime)
                .eq(OrderItem::getOrderType, OrderType.YS)); //必须是关单后的

        //多家门店的订单----将同一货品进行合并
//        List<OrderItem> list_result = new ArrayList<>();
        BigDecimal bg_order_sum_day  = new BigDecimal("0");
        BigDecimal bg_actual_sum_day  = new BigDecimal("0");
        Map<Integer, List<OrderItem>> map_goodsId_list = list.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));

        for (List<OrderItem> list_order_items : map_goodsId_list.values()){
            OrderItem orderItem = list_order_items.get(0);
            //订单量
            BigDecimal bg_order_count = new BigDecimal("0");
            //实收量
            BigDecimal bg_actual_count = new BigDecimal("0");

            //计算金额
            BigDecimal sum_order  = new BigDecimal("0");
            BigDecimal sum_actual = new BigDecimal("0");


            for (OrderItem item : list_order_items){
                BigDecimal bg_this_ordercount = new BigDecimal(item.getOrderCount()).multiply(item.getRatio());
                bg_order_count = bg_order_count.add(bg_this_ordercount);
                if (!StrUtil.isEmptyIfStr(item.getGoodsPrice())){
                    sum_order = sum_order.add(new BigDecimal(item.getGoodsPrice()).multiply(bg_this_ordercount));
                }
                if ( !StrUtil.isEmptyIfStr(item.getActualCount())){
                    BigDecimal bg_this_actualcount = new BigDecimal(item.getActualCount());
                    bg_actual_count = bg_actual_count.add(bg_this_actualcount);
                    if (!StrUtil.isEmptyIfStr(item.getActualPrice()) ){
                        sum_actual = sum_actual.add(new BigDecimal(item.getActualPrice()).multiply(bg_this_ordercount));
                    }
                }


            }
            //设置订单量与实收量
            orderItem.setOrderCount(bg_order_count.setScale(1,RoundingMode.HALF_UP).toPlainString());
            orderItem.setActualCount(bg_actual_count.setScale(1,RoundingMode.HALF_UP).toPlainString());
            //设置图片--太大了--去掉
            orderItem.setImage64("");

            if (bg_order_count.doubleValue() ==0){
                orderItem.setPercentSumMatch("0");
            }else{
                BigDecimal percent_sum_match = bg_actual_count.divide(bg_order_count, 2, RoundingMode.HALF_UP);
                orderItem.setPercentSumMatch(percent_sum_match.toPlainString());
            }
            orderItem.setSum(sum_order.toPlainString());
            orderItem.setActualSum(sum_actual.toPlainString());

            //总报表金额
            bg_order_sum_day = bg_order_sum_day.add(sum_order).setScale(1,RoundingMode.HALF_UP);
            bg_actual_sum_day = bg_actual_sum_day.add(sum_actual).setScale(1,RoundingMode.HALF_UP);





            //门店数
            long md_count = list_order_items.stream().map(OrderItem::getMdId).distinct().count();

            orderItem.setMdCount(md_count+"");
//            list_result.add(orderItem);
            pojo.getList().add(orderItem);
        }

        //总金额
        pojo.setOrderSum(bg_order_sum_day.toPlainString());
        pojo.setActualSum(bg_actual_sum_day.toPlainString());
        //品种数
        pojo.setPzCount(map_goodsId_list.size()+"");
        //门店数
        pojo.setMdCount(list.stream().map(OrderItem::getMdId).distinct().count()+"");



        return Result.success(pojo);
    }


    /**
     * 每日报表中请求图片地址
     */
    @RequestMapping("/getItemById")
    public Result getItemById(int orderItemId){
        return  Result.success(orderItemService.getById(orderItemId));
    }



}

























