package com.lans.scm.controller.mobile.xcx.chart;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.OrderItem;
import com.lans.scm.common.OrderType;
import com.lans.scm.json.mobile.xcx.chart.CusJsonBean;
import com.lans.scm.json.mobile.xcx.chart.SerailBean;
import com.lans.scm.json.mobile.xcx.chart.UChartBean;
import com.lans.scm.service.OrderItemService;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("xcx/mdgoodsdetail")
public class MdGoodsDetailController {
    @Autowired
    OrderItemService orderItemService;

    /**
     * 获取一段时间内价格的走势
     * 同一个门店中的同一个货品
     */
    @GetMapping(value = "queryPriceChart")
    public Result queryPriceChart(String startTime, String endTime, int goodsId,int mdId) {

        List<CusJsonBean> list_order_count   = new ArrayList<>();
        List<CusJsonBean> list_actual_count   = new ArrayList<>();




        //1.计算两个日期相隔多少天
        LocalDate startTime_l = LocalDate.parse(startTime);
        LocalDate endTime_l = LocalDate.parse(endTime);
        long daysBetween = ChronoUnit.DAYS.between(startTime_l, endTime_l) + 1; //这里需要的是跨度
        LambdaQueryWrapper<OrderItem> eq = new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getMdId,mdId).eq(OrderItem::getGoodsId, goodsId)
                .eq(OrderItem::getOrderType, OrderType.YS);
        if (startTime.equals(endTime)) { //同一天时候
            eq.like(OrderItem::getPlainTime, startTime);
        } else {
            String endTime2 = endTime+" 23:59:59";
            eq.ge(OrderItem::getPlainTime, startTime)
                    .le(OrderItem::getPlainTime, endTime2);
        }
        List<OrderItem> list = orderItemService.list(eq);

        //横坐标-------------是日期
        //1.以到货日期进行区分----都是同一个门店中的同一个货品
        Map<String, List<OrderItem>> map_date_list = list.stream().collect(Collectors.groupingBy(item -> DateUtils.date2string3(item.getPlainTime())));

//        Set<String> set_date = map_date_list.keySet();
//        ArrayList<String> list_date = new ArrayList<>(set_date); //横坐标---日期---一共有categories个节点
//        ArrayList<SerailBean> list_series = new ArrayList<>(); //纵坐标---单价
//
//         SerailBean serailBean = new SerailBean();
//        list_series.add(serailBean);
//         serailBean.setName("单价");
//         List<String> list_price = new ArrayList<>();
//         serailBean.setData(list_price);


        map_date_list.forEach((date, list_date_items) -> {
            //计算价格---还是均价呢
//            OrderItem orderItem = list_date_items.get(0);


            CusJsonBean bean_ordercount = new CusJsonBean();
            bean_ordercount.setKey(date);



            CusJsonBean bean_actualcount = new CusJsonBean();
            bean_actualcount.setKey(date);



            //要的是订货金额
            BigDecimal bg_order_count = new BigDecimal("0");
            BigDecimal bg_actual_count = new BigDecimal("0");
            for (OrderItem item : list_date_items) {
                bg_order_count = bg_order_count.add(new BigDecimal(item.getOrderCount()));
                if (!StrUtil.isEmptyIfStr(item.getActualCount())){
                    bg_actual_count = bg_actual_count.add(new BigDecimal(item.getActualCount()));
                }
            }

            String order_count_total = bg_order_count.setScale(1, RoundingMode.HALF_UP).toPlainString();
            bean_ordercount.setValue(order_count_total);
            list_order_count.add(bean_ordercount);


            String actual_count_total = bg_actual_count.setScale(1, RoundingMode.HALF_UP).toPlainString();
            bean_actualcount.setValue(actual_count_total);
            list_actual_count.add(bean_actualcount);
        });

        //构建数据

        //1.先排序
        list_order_count.sort(Comparator.comparing(CusJsonBean::getKey));
        list_actual_count.sort(Comparator.comparing(CusJsonBean::getKey));


        //2.构建数据
       UChartBean bean = new UChartBean();
       SerailBean serailBean = new SerailBean();
       bean.getSeries().add(serailBean);


        SerailBean serailBean2 = new SerailBean();
        bean.getSeries().add(serailBean2);

        if (!list.isEmpty()){
            OrderItem orderItem = list.get(0);
            serailBean.setName("订货量/"+orderItem.getUnit());
            serailBean2.setName("实收量/"+orderItem.getUnitWeight());
        }else{
            serailBean.setName("订货量");
            serailBean2.setName("实收量");
        }

       list_order_count.forEach(item ->{
           bean.getCategories().add(item.getKey());
           serailBean.getData().add(item.getValue());
       });

        list_actual_count.forEach(item ->{
            serailBean2.getData().add(item.getValue());
        });

        return Result.success(bean);
    }
}

































