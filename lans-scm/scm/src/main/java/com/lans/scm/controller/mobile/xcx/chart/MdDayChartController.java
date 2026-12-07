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

@RestController
@RequestMapping("xcx/mdchart")
public class MdDayChartController {
    @Autowired
    private OrderItemService orderItemService;
    @RequestMapping("/queryMdTodayChart")
    public Result queryMdTodayChart(int mdId, String plainTime) {

        DayChartPojo<OrderItem> pojo = new DayChartPojo<OrderItem>();

        List<OrderItem> list = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getMdId, mdId)
                .like(OrderItem::getPlainTime, plainTime)
                .eq(OrderItem::getOrderType, OrderType.YS));


        BigDecimal bg_order_sum_day  = new BigDecimal("0");
        BigDecimal bg_actual_sum_day  = new BigDecimal("0");

        for (OrderItem item : list){
            //计算金额
            BigDecimal sum_order  = new BigDecimal("0");
            BigDecimal sum_actual = new BigDecimal("0");

           //计算订单量
            BigDecimal bg_order_count = new BigDecimal(item.getOrderCount()).multiply(item.getRatio());


            if (!StrUtil.isEmptyIfStr(item.getGoodsPrice()) && !StrUtil.isEmptyIfStr(item.getOrderCount())){
                sum_order = bg_order_count.multiply(new BigDecimal(item.getGoodsPrice())).setScale(1,RoundingMode.HALF_UP);
            }
            if (!StrUtil.isEmptyIfStr(item.getActualPrice()) && !StrUtil.isEmptyIfStr(item.getActualCount())){
                sum_actual = new BigDecimal(item.getActualCount()).multiply(new BigDecimal(item.getActualPrice())).setScale(1,RoundingMode.HALF_UP);
            }

            if (StrUtil.isEmptyIfStr(item.getActualCount()) || StrUtil.isEmptyIfStr(item.getOrderCount())){
                item.setPercentSumMatch("0");
            }else{
                //交付率
                BigDecimal   percent_sum_match = new BigDecimal(item.getActualCount()).divide(bg_order_count,2,RoundingMode.DOWN);
                item.setPercentSumMatch(percent_sum_match.toPlainString());
            }
            item.setSum(sum_order.toPlainString());
            //替换订单量---加了单位--使用旧的订货量
//            item.setOrderCount(bg_order_count.toPlainString());
            item.setActualSum(sum_actual.toPlainString());

            //图片进行优化-------->不下发,预览图片时,单独请求图片
            if (!StrUtil.isEmptyIfStr(item.getImage64())){
                item.setImage64("data:image/png");
            }

            //总报表金额
            bg_order_sum_day = bg_order_sum_day.add(sum_order).setScale(1,RoundingMode.HALF_UP);
            bg_actual_sum_day = bg_actual_sum_day.add(sum_actual).setScale(1,RoundingMode.HALF_UP);
        };

        pojo.setList(list);
        //总金额
        pojo.setOrderSum(bg_order_sum_day.toPlainString());
        pojo.setActualSum(bg_actual_sum_day.toPlainString());
        //品种数
        pojo.setPzCount(list.stream().map(OrderItem::getGoodsId).distinct().count()+"");
        //缺货条数
        pojo.setQhCount(list.stream().filter(item -> StrUtil.isEmptyIfStr(item.getActualCount())).count()+"");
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

























