package com.lans.scm.service.impl;

import cn.hutool.core.lang.Pair;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.*;
import com.lans.scm.common.OrderItemState;
import com.lans.scm.json.OrderActualPojo;
import com.lans.scm.json.mobile.OrderPojo;
import com.lans.scm.mapper.SupplierMapper;
import com.lans.scm.service.DeptService;
import com.lans.scm.service.GoodsUnitService;
import com.lans.scm.service.OrderItemService;
import com.lans.scm.mapper.OrderItemMapper;
import com.lans.scm.service.OrderService;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.OrderItemUtils;
import org.apache.tomcat.websocket.PojoHolder;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author HP
 * @description 针对表【order_item】的数据库操作Service实现
 * @createDate 2024-03-05 19:55:38
 */
@Service
public class OrderItemServiceImpl extends ServiceImpl<OrderItemMapper, OrderItem>
        implements OrderItemService {

    @Autowired
    OrderService orderService;
    @Autowired
    DeptService deptService;
    @Autowired
    OrderItemMapper orderItemMapper;
    @Autowired
    SupplierMapper supplierMapper;
    @Autowired
    GoodsUnitService goodsUnitService;

    @Override
    public List<OrderItem> handler_hb_bygoodsid(List<OrderItem> list_orderitem_multiple) {
        /**
         * 存在问题----将原始数据进行修改了--某些情况下,可能存在问题---待验证
         * 使用BeanUtils.copyProperties---解决修改数据问题
         */
        List<OrderItem> list_orderitems_md_hb = new ArrayList<>();
        Map<Integer, List<OrderItem>> map_goodId_items_hebing = list_orderitem_multiple.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));
        map_goodId_items_hebing.forEach((goodId, list1) -> {

            OrderItem items_first = list1.get(0);
            OrderItem item_result = new OrderItem();
            //重新创建一个新的对象用来存放
            BeanUtils.copyProperties(items_first, item_result, "id", "orderId");
            //一个商品下的一个门店下的多个订单
            Map<Integer, List<OrderItem>> map_goods_md_items = list1.stream().collect(Collectors.groupingBy(OrderItem::getMdId));
            List<String> list_md_ordercount_info = new ArrayList<>();
            map_goods_md_items.forEach((mdid, list_md_items) -> {
                Dept dept_md = deptService.getById(mdid);
                //配送中心进来的话,是没有门店的
                if (dept_md == null) return;
                //计算当个商品下一个门店里的总量
//                BigDecimal item_orderCount_total = new BigDecimal("0");
                BigDecimal item_base_orderCount_total = new BigDecimal("0");
                for (OrderItem item : list_md_items) {
                    item_base_orderCount_total = item_base_orderCount_total.add(item.getBaseOrderCount());
                }
                //龙湖店-2,平阳银泰店-3
                String info = dept_md.getDeptName() + "-" + item_base_orderCount_total.toPlainString();
                list_md_ordercount_info.add(info);
            });
            item_result.setList_md_count_info(list_md_ordercount_info.stream().collect(Collectors.joining(",")));

            String list_hb_oi_ids = list1.stream().map(oi -> oi.getId() + "").collect(Collectors.joining(","));
            item_result.setList_hb_oi_ids(list_hb_oi_ids);

            //计算总量
//            BigDecimal item_orderCount_total = new BigDecimal("0");
            BigDecimal item_base_orderCount_total = new BigDecimal("0");

            for (OrderItem item : list1) {
//                item_orderCount_total = item_orderCount_total.add(new BigDecimal(item.getOrderCount()));
                item_base_orderCount_total = item_base_orderCount_total.add(item.getBaseOrderCount());
            }
            item_result.setOrderCount(item_base_orderCount_total.toPlainString());
            item_result.setBaseOrderCount(item_base_orderCount_total);
            item_result.setGoodsPrice(items_first.getBasePrice().toPlainString());
            item_result.setUnit(items_first.getBaseUnitName());
            item_result.setRatio(BigDecimal.ONE);


            //计算金额
//            BigDecimal item_sum = OrderItemUtils.getItemOrderSumWithRatio(item_result);
            BigDecimal item_sum = item_result.getBaseOrderCount().multiply(item_result.getBasePrice());


            item_result.setSum(item_sum.toPlainString());
            list_orderitems_md_hb.add(item_result);
        });
        return list_orderitems_md_hb;
    }

    @Override
    public List<OrderItem> handler_hb_bygoodsid2(List<OrderItem> list_orderitem_multiple) {
        List<OrderItem> list_orderitems_md_hb = new ArrayList<>();
        Map<Integer, List<OrderItem>> map_goodId_items_hebing = list_orderitem_multiple.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));
        for (List<OrderItem> list_goods_items : map_goodId_items_hebing.values()) {
            OrderItem items_first = list_goods_items.get(0);

            OrderItem item_result = new OrderItem();
            //重新创建一个新的对象用来存放
            BeanUtils.copyProperties(items_first, item_result, "id", "orderId");
            String list_hb_oi_ids = list_goods_items.stream().map(oi -> oi.getId() + "").collect(Collectors.joining(","));
            //设置下级ids
            item_result.setSubids(list_hb_oi_ids);
            //计算总量
//            BigDecimal item_orderCount_total = new BigDecimal("0");
            BigDecimal item_base_orderCount_total = new BigDecimal("0");
//            需要判断订货单位是否一样--判断比例就可以了
            BigDecimal ratio = items_first.getRatio();
            for (OrderItem item : list_goods_items) {
                if (ratio.compareTo(item.getRatio()) != 0) {
                    throw new RuntimeException(item.getGoodsName() + ": 合单时,订货单位不一致"); //直接抛出异常算了
                }
//                item_orderCount_total = item_orderCount_total.add(new BigDecimal(item.getOrderCount()));
                item_base_orderCount_total = item_base_orderCount_total.add(item.getBaseOrderCount());
            }

            //只要合并---就用最小单位
            item_result.setOrderCount(item_base_orderCount_total.toPlainString());
//            item_result.setOrderCount(item_orderCount_total.toPlainString());
            item_result.setBaseOrderCount(item_base_orderCount_total);//设置主计量数据
            item_result.setPsCount(item_base_orderCount_total.toPlainString());//临时设置配送量为订货量
            item_result.setGoodsPrice(items_first.getBasePrice().toPlainString());//价格---价格也不能进行复位的
            item_result.setUnit(items_first.getBaseUnitName());//单位---基准单位是一样的--不用动---订货单位也是一样的,不用动
            item_result.setRatio(BigDecimal.ONE);//比例进行复位---比例也不用复位了
            list_orderitems_md_hb.add(item_result);
        }
        ;
        return list_orderitems_md_hb;
    }

    @Override
    public List<OrderItem> handler_hb_bygoodsid3(List<OrderItem> list_orderitem_multiple) {
        List<OrderItem> list_orderitems_md_hb = new ArrayList<>();
        Map<Integer, List<OrderItem>> map_goodId_items_hebing = list_orderitem_multiple.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));
        for (List<OrderItem> list_goods_items2 : map_goodId_items_hebing.values()) {

            //依据货品进行分组
            //分组后--再依据单位进行分组
            Map<String, List<OrderItem>> map_unit_list = list_goods_items2.stream().collect(Collectors.groupingBy(OrderItem::getUnit));

            for (List<OrderItem> list_unit_goods : map_unit_list.values()) {
                OrderItem items_first = list_unit_goods.get(0);

                OrderItem item_result = new OrderItem();
                //重新创建一个新的对象用来存放
                BeanUtils.copyProperties(items_first, item_result, "id", "orderId");
                String list_hb_oi_ids = list_unit_goods.stream().map(oi -> oi.getId() + "").collect(Collectors.joining(","));
                //设置下级ids
                item_result.setSubids(list_hb_oi_ids);
                //计算总量
                BigDecimal item_orderCount_total = new BigDecimal("0");
                BigDecimal item_base_orderCount_total = new BigDecimal("0");
//            需要判断订货单位是否一样--判断比例就可以了
                BigDecimal ratio = items_first.getRatio();
                for (OrderItem item : list_unit_goods) {
                    if (ratio.compareTo(item.getRatio()) != 0) {
                        throw new RuntimeException(item.getGoodsName() + ": 合单时,订货单位不一致"); //直接抛出异常算了
                    }
                    item_orderCount_total = item_orderCount_total.add(new BigDecimal(item.getOrderCount()));
                    item_base_orderCount_total = item_base_orderCount_total.add(item.getBaseOrderCount());
                }

                //只要合并---就用最小单位
//                item_result.setOrderCount(item_base_orderCount_total.toPlainString());
                item_result.setOrderCount(item_orderCount_total.toPlainString());
                item_result.setBaseOrderCount(item_base_orderCount_total);//设置主计量数据
//                item_result.setPsCount(item_base_orderCount_total.toPlainString());//临时设置配送量为订货量
                item_result.setPsCount(item_orderCount_total.toPlainString());//临时设置配送量为订货量
//                item_result.setGoodsPrice(items_first.getBasePrice().toPlainString());//价格---价格也不能进行复位的
//                item_result.setUnit(items_first.getBaseUnitName());//单位---基准单位是一样的--不用动---订货单位也是一样的,不用动
                item_result.setUnit(items_first.getUnit());//单位---基准单位是一样的--不用动---订货单位也是一样的,不用动
//                item_result.setRatio(BigDecimal.ONE);//比例进行复位---比例也不用复位了---比例不用变
                list_orderitems_md_hb.add(item_result);
            }


        }
        ;
        return list_orderitems_md_hb;
    }

    @Override
    public List<OrderItem> getUnweightItems(List<OrderItem> list) {
//        return  list.stream().filter(item ->item.getState() != OrderItemState.WEIGHTBACKDJ && item.getState() != OrderItemState.WEIGHTDJ).toList();
        return list.stream().filter(item -> item.getState() == OrderItemState.INIT).toList();
    }

    @Override
    public List<OrderItem> getWeightItems(List<OrderItem> list) {
        return list.stream().filter(item -> item.getState() == OrderItemState.WEIGHTBACKDJ || item.getState() == OrderItemState.WEIGHTDJ).toList();

    }

    @Override
    public String calTotalMoney(List<OrderItem> list) {
        //2.1计算合单的金额总和
        BigDecimal order_money_total = new BigDecimal("0");
        for (OrderItem item : list) {
            //1.单个商品的价格
//            BigDecimal item_sum = OrderItemUtils.getItemOrderSumWithRatio(item);
            BigDecimal item_sum = item.getBaseOrderCount().multiply(item.getBasePrice());

            order_money_total = order_money_total.add(item_sum);
        }
        return order_money_total.setScale(1, RoundingMode.DOWN).toPlainString();
    }

    @Override
    public String calTotalMoney2(List<OrderItem> list) {
        //2.1计算合单的金额总和
        BigDecimal order_money_total = new BigDecimal("0");
        for (OrderItem item : list) {
            BigDecimal item_sum = OrderItemUtils.getItemZbOrderSumWithRatio(item);
            order_money_total = order_money_total.add(item_sum);
        }
        return order_money_total.setScale(1, RoundingMode.DOWN).toPlainString();
    }

    @Override
    public String calActualTotalMoney(List<OrderItem> list) {
        //2.1计算合单的金额总和
        BigDecimal order_money_total = new BigDecimal("0");
        for (OrderItem item : list) {
            //1.单个商品的价格
            BigDecimal item_sum = OrderItemUtils.getItemActualSum(item);
//            BigDecimal item_sum = new BigDecimal(item.getActualPrice()).multiply(new BigDecimal(item.getActualCount()));
            order_money_total = order_money_total.add(item_sum);
        }
        return order_money_total.setScale(1, RoundingMode.DOWN).toPlainString();
    }

    @Override
    public Pair<String, String> calActualCountAndMoney(List<OrderItem> list) {
        //2.1计算合单的金额总和
        BigDecimal order_money_total = new BigDecimal("0");
        BigDecimal order_yscount_total = new BigDecimal("0");
        for (OrderItem item : list) {
            BigDecimal item_sum = OrderItemUtils.getItemActualSum(item);
            order_money_total = order_money_total.add(item_sum);
            order_yscount_total = order_yscount_total.add(new BigDecimal(item.getActualCount() == null ? "0" : item.getActualCount()));
        }
        String money = order_money_total.setScale(1, RoundingMode.DOWN).toPlainString();
        String count = order_yscount_total.setScale(1, RoundingMode.DOWN).toPlainString();
        return new Pair<>(count, money);
    }

    @Override
    public OrderActualPojo calOrderAndActualCountAndMoney(List<OrderItem> list) {
        //2.1计算合单的金额总和
        BigDecimal order_ysmoney_total = new BigDecimal("0");
        BigDecimal order_yscount_total = new BigDecimal("0");

        BigDecimal order_money_total = new BigDecimal("0");
        BigDecimal order_count_total = new BigDecimal("0");
        for (OrderItem item : list) {
            //验收
            BigDecimal item_actual_sum = OrderItemUtils.getItemActualSum(item);
            order_ysmoney_total = order_ysmoney_total.add(item_actual_sum);
            order_yscount_total = order_yscount_total.add(new BigDecimal(item.getActualCount() == null ? "0" : item.getActualCount()));

            //订货
            BigDecimal order_item_sum = OrderItemUtils.getItemOrderSumWithRatio(item);
            BigDecimal order_item_count = OrderItemUtils.getItemOrderCountWithRatio(item);
            order_money_total = order_money_total.add(order_item_sum);
            order_count_total = order_count_total.add(order_item_count);

        }
//        String ys_money = order_ysmoney_total.setScale(1, RoundingMode.DOWN).toPlainString();
//        String ys_count = order_yscount_total.setScale(1, RoundingMode.DOWN).toPlainString();
//
//        String order_money = order_money_total.setScale(1, RoundingMode.DOWN).toPlainString();
//        String order_count = order_count_total.setScale(1, RoundingMode.DOWN).toPlainString();


        OrderActualPojo pojo = new OrderActualPojo();
        pojo.setActualMoney(order_ysmoney_total);
        pojo.setActualCount(order_yscount_total);
        pojo.setOrderMoney(order_money_total);
        pojo.setOrderCount(order_count_total);
        return pojo;
    }

    @Override
    public String calTimeLengthByItems(List<OrderItem> list) {
        if (list.isEmpty()) return "";
        List<String> list_times = new ArrayList<>();
        list.forEach(unbinditem -> {
            //e1:查找订单
            Order order = orderService.getById(unbinditem.getOrderId());
            String createTime = DateUtils.format(order.getCreateTime()).split(" ")[0];
            if (!list_times.contains(createTime)) {
                list_times.add(createTime);
            }
        });
        //e2:排序
        List<String> list_times_unbind_sorted = list_times.stream().sorted().toList();
        String timeLength = "";
        if (list_times_unbind_sorted.size() == 1) {
            timeLength = list_times_unbind_sorted.get(0);
        } else {
            String startTime = list_times_unbind_sorted.get(0);
            String endTime = list_times_unbind_sorted.get(list_times_unbind_sorted.size() - 1);
            if (startTime.equals(endTime)) {
                timeLength = startTime;
            } else {
                timeLength = startTime + " 至 " + endTime;
            }
        }


        return timeLength;
    }

    @Override
    public int deleteByOrderId_real(long orderId) {
        return orderItemMapper.deleteByOrderId_real(orderId);
    }

    @Override
    public int deleteByOrderIds_real(String orderIds) {
        return orderItemMapper.deleteByOrderIds_real(orderIds);
    }

    @Override
    public List<OrderPojo> buildZbGysPszxOrder(List<OrderItem> list_result_items) {
        List<OrderPojo> list = new ArrayList<>();
        Map<Date, List<OrderItem>> map_date_ampm = list_result_items.stream().collect(Collectors.groupingBy(OrderItem::getPlainTime));
        map_date_ampm.forEach((date_ampm, list_ampm_items) -> {
            //5.以供应商进行区分
            Map<Integer, List<OrderItem>> map_date_supplierid_items = list_ampm_items.stream().collect(Collectors.groupingBy(OrderItem::getSupplierId2));
            map_date_supplierid_items.forEach((supplierid2, list_date_supplier_items) -> {
                //同一个供应商---只显示已关单的和未关单的
                List<OrderItem> list_unweight_items = getUnweightItems(list_date_supplier_items);
                List<OrderItem> list_weight_items = getWeightItems(list_date_supplier_items);
                if (!list_unweight_items.isEmpty()) { //未关单
                    Supplier supplier = supplierMapper.getById(supplierid2);
                    OrderPojo order = new OrderPojo();
                    order.setPlainTime(DateUtils.format(date_ampm));
                    //供应商名称
                    if (supplier == null) { //无供应商
                        order.setSupplierName("无供应商");
                    } else {
                        order.setSupplierName(supplier.getSupplierName());
                    }
                    //设置供应商
                    order.setSupplierId(supplierid2);
                    //门店数量
                    long count_md = list_unweight_items.stream().map(OrderItem::getMdId).distinct().count();
                    order.setCount_md(count_md + "");
                    //种类数量
                    long count_items = list_unweight_items.stream().map(OrderItem::getGoodsId).distinct().count();
                    order.setCount_orderitem(count_items + "");
                    //金额
                    String totalMoney = calTotalMoney2(list_unweight_items);
                    order.setSum(totalMoney);
                    order.setState("2");//未关单
                    list.add(order);
                }

                if (!list_weight_items.isEmpty()) {//已关单
                    Supplier supplier = supplierMapper.getById(supplierid2);
                    OrderPojo order = new OrderPojo();
                    order.setPlainTime(DateUtils.format(date_ampm));
                    //供应商名称
                    if (supplier == null) { //无供应商
                        order.setSupplierName("无供应商");
                    } else {
                        order.setSupplierName(supplier.getSupplierName());
                    }
//                    order.setSupplierName(supplier.getSupplierName());
                    //设置供应商
                    order.setSupplierId(supplierid2);
                    //门店数量
                    long count_md = list_weight_items.stream().map(OrderItem::getMdId).distinct().count();
                    order.setCount_md(count_md + "");
                    //种类数量
                    long count_items = list_weight_items.stream().map(OrderItem::getGoodsId).distinct().count();
                    order.setCount_orderitem(count_items + "");
                    //金额
                    String totalMoney = calTotalMoney2(list_weight_items);
                    order.setSum(totalMoney);
                    order.setState("1");//已关单
                    list.add(order);
                }
            });
        });
        return list;
    }

    @Override
    public void addMultiUnitAttr(OrderItem item) {
        //这里就是多单位----单位是1头,但是要称重
        if (item.isMultiUnit()) {
            //1.找出他的所有单位出来
            List<GoodsUnit> list_units = goodsUnitService.queryListUnits(item.getGoodsId());
            if (list_units.size() > 1) {
                //获取第二个算了---后续可以动态计算--看哪个单位合适,再获取
                GoodsUnit goodsUnit = list_units.get(1);
                //设置单位名名称,设置单价----金额什么的是不会变的
                //  100斤-------10头---数据库中是100斤,单价是1元/斤---1:10
                if (goodsUnit.getRatio().compareTo(item.getBaseOrderCount()) > 0) {
                    //重新计算orderCount和价格
                    BigDecimal virtualOrderCount = item.getBaseOrderCount().divide(goodsUnit.getRatio(), 2, RoundingMode.HALF_UP);
                    BigDecimal virtualPrice = item.getBasePrice().multiply(goodsUnit.getRatio());
                    item.setOrderCount(virtualOrderCount.toPlainString());//1头
                    item.setGoodsPrice(virtualPrice.toPlainString());//10元
                    //虚拟替换单位
                    item.setUnit(goodsUnit.getCurrUnitName());//头

                }
            }
        }
    }


}




