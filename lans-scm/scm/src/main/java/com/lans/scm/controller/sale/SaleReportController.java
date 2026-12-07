package com.lans.scm.controller.sale;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.CustomerType;
import com.lans.scm.bean.OrderItemSale;
import com.lans.scm.bean.OrdersSale;
import com.lans.scm.common.SaleTypes;
import com.lans.scm.service.CustomerTypeService;
import com.lans.scm.service.OrderItemSaleService;
import com.lans.scm.service.OrdersSaleService;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 销售报表控制器
 */
@RestController
@RequestMapping("/sale/report")
public class SaleReportController {

    @Autowired
    private OrdersSaleService ordersSaleService;

    @Autowired
    private OrderItemSaleService orderItemSaleService;
    @Autowired
    CustomerTypeService customerTypeService;

    /**
     * 合并报表 - 按货品汇总销售数据
     * 直接查询 order_sale_item 表，使用其 enterpriseId 和 createTime 字段
     *
     * @param startDate    开始日期
     * @param endDate      结束日期
     * @param customerName 客户名称（可选）
     * @param custTypeName 客户类别名称（可选）
     * @return 按货品汇总的销售数据
     */
    @GetMapping("/listGoodsReport")
    public Result listGoodsReport(
            @RequestParam("startDate") LocalDate startDate,
            @RequestParam("endDate") LocalDate endDate,
            int currentPage, int pageSize,
            @RequestParam(value = "goodsName", required = false) String goodsName,
            @RequestParam(value = "customerName", required = false) String customerName,
            @RequestParam(value = "settleCustomerName", required = false) String settleCustomerName,
            @RequestParam(value = "custTypeName", required = false) String custTypeName,
            Integer saleType) {

        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.plusDays(1).atStartOfDay();

        //1.分组--分页--需要使用的wrapper---先查出最终的page--然后替换records
        LambdaQueryWrapper<OrderItemSale> wrapper = new LambdaQueryWrapper<OrderItemSale>()
                .eq(OrderItemSale::getEnterpriseId, LansTools.getEnterPriseId())
                .between(OrderItemSale::getCreateTime, startDateTime, endDateTime)
                //使用分组--只能使用select--获取分组的字段
                .select(OrderItemSale::getGoodsId)
                //进行分组-----分页使用
                .groupBy(OrderItemSale::getGoodsId);

        //2.自己拼接需要使用的wrapper--用来替换分页中的records的
        LambdaQueryWrapper<OrderItemSale> wrapper2 = new LambdaQueryWrapper<OrderItemSale>()
                .eq(OrderItemSale::getEnterpriseId, LansTools.getEnterPriseId())
                .between(OrderItemSale::getCreateTime, startDateTime, endDateTime);

        //查询子级使用
        LambdaQueryWrapper<OrderItemSale> wrapper3 = new LambdaQueryWrapper<OrderItemSale>()
                .eq(OrderItemSale::getEnterpriseId, LansTools.getEnterPriseId())
                .between(OrderItemSale::getCreateTime, startDateTime, endDateTime);

        if (saleType != null){
          wrapper.eq(OrderItemSale::getSaleType, saleType);
          wrapper2.eq(OrderItemSale::getSaleType, saleType);
          wrapper3.eq(OrderItemSale::getSaleType, saleType);
        }else{
            wrapper.ne(OrderItemSale::getSaleType, SaleTypes.GIFT)
                    .ne(OrderItemSale::getSaleType, SaleTypes.ATTACH);
            wrapper2.ne(OrderItemSale::getSaleType, SaleTypes.GIFT)
                    .ne(OrderItemSale::getSaleType, SaleTypes.ATTACH);
            wrapper3.ne(OrderItemSale::getSaleType, SaleTypes.GIFT)
                    .ne(OrderItemSale::getSaleType, SaleTypes.ATTACH);
        }


        if (!StrUtil.isEmptyIfStr(customerName)) {
            wrapper.like(OrderItemSale::getCustomerName, customerName);
            wrapper2.like(OrderItemSale::getCustomerName, customerName);
        }
        if (!StrUtil.isEmptyIfStr(settleCustomerName)) {
            wrapper.like(OrderItemSale::getSettleCustomerName, settleCustomerName);
            wrapper2.like(OrderItemSale::getSettleCustomerName, settleCustomerName);
            wrapper3.like(OrderItemSale::getSettleCustomerName, settleCustomerName);
        }
        if (!StrUtil.isEmptyIfStr(custTypeName)) {
            wrapper.exists("select 1 from customer_type where name LIKE CONCAT('%', {0}, '%') and customer_type.id =  order_item_sale.custTypeId",custTypeName);
            wrapper2.exists("select 1 from customer_type where name LIKE CONCAT('%', {0}, '%') and customer_type.id =  order_item_sale.custTypeId",custTypeName);
            wrapper3.exists("select 1 from customer_type where name LIKE CONCAT('%', {0}, '%') and customer_type.id =  order_item_sale.custTypeId",custTypeName);

//            wrapper.like(OrderItemSale::getCustTypeName, custTypeName);
//            wrapper2.like(OrderItemSale::getCustTypeName, custTypeName);
        }
        if (!StrUtil.isEmptyIfStr(goodsName)) {
            wrapper.like(OrderItemSale::getGoodsName, goodsName);
            //wrapper中会确定goods--所以这里就不需要了
        }
        //3.查出最终需要的分页数据
        Page<OrderItemSale> page = orderItemSaleService.page(new Page<>(currentPage, pageSize), wrapper);

        List<Integer> list_goodsIds = page.getRecords().stream().map(OrderItemSale::getGoodsId).toList();
        if (!list_goodsIds.isEmpty()){
            wrapper2.in(OrderItemSale::getGoodsId, list_goodsIds);
            //4.依据分页中的数据---查出具体的详单---然后进行构造
            List<OrderItemSale> list_all_goods_items = orderItemSaleService.list(wrapper2);


            //客户子级查找
            if (!StrUtil.isEmptyIfStr(customerName)) {
                list_all_goods_items = orderItemSaleService.listChildCustomerOrdersByItemSales(list_all_goods_items,wrapper3);
            }

            ArrayList<OrderItemSale> list_result = new ArrayList<>();
            // a. 按货品ID分组汇总
            Map<Integer, List<OrderItemSale>> goodsGroupMap = list_all_goods_items.stream()
                    .collect(Collectors.groupingBy(OrderItemSale::getGoodsId));

            // b. 以货品区分
            for (Map.Entry<Integer, List<OrderItemSale>> entry : goodsGroupMap.entrySet()) {
                Integer goodsId = entry.getKey();
                List<OrderItemSale> list_goods_items = entry.getValue();
                OrderItemSale item_first = list_goods_items.get(0);
                OrderItemSale itemSale_copy_parent = new OrderItemSale();
//                BeanUtils.copyProperties(item_first, itemSale_copy_parent, "id");
                BeanUtils.copyProperties(item_first, itemSale_copy_parent);

                //以客户区分
                Map<Integer, List<OrderItemSale>> map_customer_list = list_goods_items.stream().collect(Collectors.groupingBy(OrderItemSale::getCustomerId));
                ArrayList<OrderItemSale> list_customer_result = new ArrayList<>();
                //客户数
                itemSale_copy_parent.setCustomerCount(map_customer_list.size());
                BigDecimal goods_total_sum = BigDecimal.ZERO;
                BigDecimal goods_total_count = BigDecimal.ZERO;

                for (Map.Entry<Integer, List<OrderItemSale>> entry2 : map_customer_list.entrySet()) {
                    Integer cutomerId = entry2.getKey();
                    List<OrderItemSale> list_customer_items = entry2.getValue();
                    OrderItemSale firstItem2 = list_customer_items.get(0);





                    // 排除自身，避免JSON无限递归----不要自己把自己添加到自己中
                    OrderItemSale itemSale_copy = new OrderItemSale();
//                    BeanUtils.copyProperties(firstItem2, itemSale_copy, "id");
                    BeanUtils.copyProperties(firstItem2, itemSale_copy );

                    itemSale_copy.setList_children(list_customer_items);//具体明细
                    list_customer_result.add(itemSale_copy);



                    CustomerType customerType = customerTypeService.getById(itemSale_copy.getCustTypeId());
                    if (customerType != null){
                        itemSale_copy.setCustTypeName(customerType.getName());
                    }




                    // 计算汇总数据
                    BigDecimal customer_order_count = BigDecimal.ZERO;
                    BigDecimal customer_sum = BigDecimal.ZERO;
                    for (OrderItemSale item : list_customer_items) {
                        customer_order_count = customer_order_count.add(item.getOrderCount() != null ? item.getOrderCount() : BigDecimal.ZERO);
                        customer_sum = customer_sum.add(item.getItemSum() != null ? item.getItemSum() : BigDecimal.ZERO);
                    }
                    goods_total_sum = goods_total_sum.add(customer_sum);
                    goods_total_count = goods_total_count.add(customer_order_count);

                    itemSale_copy.setOrderCount(customer_order_count);
                    itemSale_copy.setItemSum(customer_sum);
                    itemSale_copy.setOrderReceiptCount(list_customer_items.size()); //单据数
                    //计算货品--客户下的---货品---客户下的---平均价格
                    itemSale_copy.setPrice(customer_sum.divide(customer_order_count, 2, RoundingMode.HALF_UP));

                }
                //计算货品下的平均价格
                itemSale_copy_parent.setPrice(goods_total_sum.divide(goods_total_count, 2, RoundingMode.HALF_UP));
                itemSale_copy_parent.setOrderCount(goods_total_count);
                itemSale_copy_parent.setItemSum(goods_total_sum);
                itemSale_copy_parent.setList_children(list_customer_result);
                list_result.add(itemSale_copy_parent);
            }
            //5.更换数据源
            page.setRecords(list_result);
            return Result.success(page);
        }else{
            return Result.success(new Page<>(currentPage, pageSize));
        }

    }

    @GetMapping("/listCustomerReport")
    public Result listCustomerReport(
            @RequestParam("startDate") LocalDate startDate,
            @RequestParam("endDate") LocalDate endDate,
            int currentPage, int pageSize,
            @RequestParam(value = "goodsName", required = false) String goodsName,
            @RequestParam(value = "customerName", required = false) String customerName,
            @RequestParam(value = "settleCustomerName", required = false) String settleCustomerName,
            @RequestParam(value = "custTypeName", required = false) String custTypeName,Long custAreId,Long custAttr,
            Integer saleType) {

        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.plusDays(1).atStartOfDay();

        //1.分组--分页--需要使用的wrapper---先查出最终的page--然后替换records
        LambdaQueryWrapper<OrderItemSale> wrapper = new LambdaQueryWrapper<OrderItemSale>()
                .eq(OrderItemSale::getEnterpriseId, LansTools.getEnterPriseId())
                .between(OrderItemSale::getCreateTime, startDateTime, endDateTime)
                //使用分组--只能使用select--获取分组的字段
                .select(OrderItemSale::getCustomerId) //按照客户分组
                //进行分组-----分页使用
                .groupBy(OrderItemSale::getCustomerId);

        //2.自己拼接需要使用的wrapper--用来替换分页中的records的
        LambdaQueryWrapper<OrderItemSale> wrapper2 = new LambdaQueryWrapper<OrderItemSale>()
                .eq(OrderItemSale::getEnterpriseId, LansTools.getEnterPriseId())
                .between(OrderItemSale::getCreateTime, startDateTime, endDateTime);

        LambdaQueryWrapper<OrderItemSale> wrapper3 = new LambdaQueryWrapper<OrderItemSale>()
                .eq(OrderItemSale::getEnterpriseId, LansTools.getEnterPriseId())
                .between(OrderItemSale::getCreateTime, startDateTime, endDateTime);

        if (!StrUtil.isEmptyIfStr(customerName)) {
            wrapper.like(OrderItemSale::getCustomerName, customerName);
            wrapper2.like(OrderItemSale::getCustomerName, customerName);
        }
        if (!StrUtil.isEmptyIfStr(settleCustomerName)) {
            wrapper.like(OrderItemSale::getSettleCustomerName, settleCustomerName);
            wrapper2.like(OrderItemSale::getSettleCustomerName, settleCustomerName);
            wrapper3.like(OrderItemSale::getSettleCustomerName, settleCustomerName);
        }
        if (saleType != null){
            wrapper.eq(OrderItemSale::getSaleType, saleType);
            wrapper2.eq(OrderItemSale::getSaleType, saleType);
            wrapper3.eq(OrderItemSale::getSaleType, saleType);
        }else{
            wrapper.ne(OrderItemSale::getSaleType, SaleTypes.GIFT)
                    .ne(OrderItemSale::getSaleType, SaleTypes.ATTACH);
            wrapper2.ne(OrderItemSale::getSaleType, SaleTypes.GIFT)
                    .ne(OrderItemSale::getSaleType, SaleTypes.ATTACH);
            wrapper3.ne(OrderItemSale::getSaleType, SaleTypes.GIFT)
                    .ne(OrderItemSale::getSaleType, SaleTypes.ATTACH);
        }
        if (!StrUtil.isEmptyIfStr(custTypeName)) {
//            wrapper.like(OrderItemSale::getCustTypeName, custTypeName);
//            wrapper2.like(OrderItemSale::getCustTypeName, custTypeName);
            wrapper.exists("select 1 from customer_type where name LIKE CONCAT('%', {0}, '%') and customer_type.id =  order_item_sale.custTypeId",custTypeName);
            wrapper2.exists("select 1 from customer_type where name LIKE CONCAT('%', {0}, '%') and customer_type.id =  order_item_sale.custTypeId",custTypeName);
            wrapper3.exists("select 1 from customer_type where name LIKE CONCAT('%', {0}, '%') and customer_type.id =  order_item_sale.custTypeId",custTypeName);

        }
        //客户区局搜索
        if (custAreId !=  null){
            wrapper.exists("select 1 from customer where customer.id = order_item_sale.customerId and customer.custAreId = "+custAreId);

        }
        //客户属性搜索
        if (custAttr != null){
            wrapper.exists("select 1 from customer where customer.id = order_item_sale.customerId and customer.custAttr = "+custAttr);

        }

        if (!StrUtil.isEmptyIfStr(goodsName)) {
            wrapper.like(OrderItemSale::getGoodsName, goodsName);
            //wrapper中会确定goods--所以这里就不需要了
        }
        //3.查出最终需要的分页数据
        Page<OrderItemSale> page = orderItemSaleService.page(new Page<>(currentPage, pageSize), wrapper);

        List<Integer> list_customerIds = page.getRecords().stream().map(OrderItemSale::getCustomerId).toList();

        System.out.println("==================");
        System.out.println(list_customerIds.size());
        if (!list_customerIds.isEmpty()){
            wrapper2.in(OrderItemSale::getCustomerId, list_customerIds);
            //4.依据分页中的数据---查出具体的详单---然后进行构造
            List<OrderItemSale> list_all_customer_items = orderItemSaleService.list(wrapper2);

            if (!StrUtil.isEmptyIfStr(customerName)) {
                list_all_customer_items = orderItemSaleService.listChildCustomerOrdersByItemSales(list_all_customer_items, wrapper3);
            }


            ArrayList<OrderItemSale> list_result = new ArrayList<>();//客户
            // a. 按客户ID分组汇总
            Map<Integer, List<OrderItemSale>> goodsGroupMap = list_all_customer_items.stream()
                    .collect(Collectors.groupingBy(OrderItemSale::getCustomerId));

            // b. 以货品区分
            for (Map.Entry<Integer, List<OrderItemSale>> entry : goodsGroupMap.entrySet()) {
                Integer customerId = entry.getKey();
                List<OrderItemSale> list_customer_items = entry.getValue();

                OrderItemSale item_first = list_customer_items.get(0);
                OrderItemSale itemSale_copy_parent = new OrderItemSale();
//                BeanUtils.copyProperties(item_first, itemSale_copy_parent, "id");
                BeanUtils.copyProperties(item_first, itemSale_copy_parent);

                CustomerType customerType = customerTypeService.getById(itemSale_copy_parent.getCustTypeId());
                if (customerType != null){
                    itemSale_copy_parent.setCustTypeName(customerType.getName());
                }



                //以客户区分
                Map<Integer, List<OrderItemSale>> map_goods_list = list_customer_items.stream().collect(Collectors.groupingBy(OrderItemSale::getGoodsId));

                ArrayList<OrderItemSale> list_goods_result = new ArrayList<>();//货品
                //货品类别数量
                itemSale_copy_parent.setGoodsCount(map_goods_list.size());
                BigDecimal goods_total_sum = BigDecimal.ZERO;
                BigDecimal goods_total_count = BigDecimal.ZERO;

                for (Map.Entry<Integer, List<OrderItemSale>> entry2 : map_goods_list.entrySet()) {
                    Integer goodsId = entry2.getKey();
                    List<OrderItemSale> list_goods_items = entry2.getValue();
                    OrderItemSale firstItem2 = list_customer_items.get(0);

                    // 排除自身，避免JSON无限递归----不要自己把自己添加到自己中
                    OrderItemSale itemSale_copy = new OrderItemSale();
//                    BeanUtils.copyProperties(firstItem2, itemSale_copy, "id");
                    BeanUtils.copyProperties(firstItem2, itemSale_copy );

                    itemSale_copy.setList_children(list_goods_items);//详情
                    list_goods_result.add(itemSale_copy);

                    // 计算汇总数据
                    BigDecimal customer_order_count = BigDecimal.ZERO;
                    BigDecimal customer_sum = BigDecimal.ZERO;
                    for (OrderItemSale item : list_goods_items) {
                        customer_order_count = customer_order_count.add(item.getOrderCount() != null ? item.getOrderCount() : BigDecimal.ZERO);
                        customer_sum = customer_sum.add(item.getItemSum() != null ? item.getItemSum() : BigDecimal.ZERO);
                    }
                    goods_total_sum = goods_total_sum.add(customer_sum);
                    goods_total_count = goods_total_count.add(customer_order_count);

                    itemSale_copy.setOrderCount(customer_order_count);
                    itemSale_copy.setItemSum(customer_sum);
                    itemSale_copy.setOrderReceiptCount(list_customer_items.size()); //单据数
                    //计算货品--客户下的---货品---客户下的---平均价格
                    itemSale_copy.setPrice(customer_sum.divide(customer_order_count, 2, RoundingMode.HALF_UP));

                }
                //计算货品下的平均价格
                itemSale_copy_parent.setPrice(goods_total_sum.divide(goods_total_count, 2, RoundingMode.HALF_UP));
                itemSale_copy_parent.setOrderCount(goods_total_count);
                itemSale_copy_parent.setItemSum(goods_total_sum);
                itemSale_copy_parent.setList_children(list_goods_result);
                list_result.add(itemSale_copy_parent);
            }
            //5.更换数据源
            page.setRecords(list_result);
            return Result.success(page);
        }else{
            return Result.success(new Page<>(currentPage, pageSize));
        }

    }

    @GetMapping("/listSeriesReport")
    public Result listSeriesReport(
            @RequestParam("startDate") LocalDate startDate,
            @RequestParam("endDate") LocalDate endDate,
            int currentPage, int pageSize,
            @RequestParam(value = "seriesName", required = false) String seriesName) {

        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.plusDays(1).atStartOfDay();

        //1.分组--分页--需要使用的wrapper---先查出最终的page--然后替换records
        LambdaQueryWrapper<OrderItemSale> wrapper = new LambdaQueryWrapper<OrderItemSale>()
                .eq(OrderItemSale::getEnterpriseId, LansTools.getEnterPriseId())
                .between(OrderItemSale::getCreateTime, startDateTime, endDateTime)
                .eq(OrderItemSale::getSaleType, SaleTypes.CCP)
                .isNotNull(OrderItemSale::getSpuId)
                //使用分组--只能使用select--获取分组的字段
                .select(OrderItemSale::getSpuId) //依据系列分组
                //进行分组-----分页使用
                .groupBy(OrderItemSale::getSpuId);

        //2.自己拼接需要使用的wrapper--用来替换分页中的records的
        LambdaQueryWrapper<OrderItemSale> wrapper2 = new LambdaQueryWrapper<OrderItemSale>()
                .eq(OrderItemSale::getSaleType, SaleTypes.CCP)
                .isNotNull(OrderItemSale::getSpuId)
                .eq(OrderItemSale::getEnterpriseId, LansTools.getEnterPriseId())
                .between(OrderItemSale::getCreateTime, startDateTime, endDateTime);

        if (!StrUtil.isEmptyIfStr(seriesName)) {
            wrapper.like(OrderItemSale::getSpuName, seriesName);
            wrapper2.like(OrderItemSale::getSpuName, seriesName);
        }

        //3.查出最终需要的分页数据
        Page<OrderItemSale> page = orderItemSaleService.page(new Page<>(currentPage, pageSize), wrapper);

        List<Integer> list_spuIds = page.getRecords().stream().map(OrderItemSale::getSpuId).toList();
        if (!list_spuIds.isEmpty()){
            wrapper2.in(OrderItemSale::getSpuId, list_spuIds);
            //4.依据分页中的数据---查出具体的详单---然后进行构造
            List<OrderItemSale> list_all_customer_items = orderItemSaleService.list(wrapper2);
            ArrayList<OrderItemSale> list_result = new ArrayList<>();//客户
            // a. 按SPU--ID分组汇总
            Map<Integer, List<OrderItemSale>> goodsGroupMap = list_all_customer_items.stream()
                    .collect(Collectors.groupingBy(OrderItemSale::getSpuId));

            // b. 以货品区分
            for (Map.Entry<Integer, List<OrderItemSale>> entry : goodsGroupMap.entrySet()) {
                Integer customerId = entry.getKey();
                List<OrderItemSale> list_spu_all_items = entry.getValue();

                OrderItemSale item_first = list_spu_all_items.get(0);
                OrderItemSale itemSale_copy_parent = new OrderItemSale();
//                BeanUtils.copyProperties(item_first, itemSale_copy_parent, "id");
                BeanUtils.copyProperties(item_first, itemSale_copy_parent);

                //以客户区分
                Map<Integer, List<OrderItemSale>> map_spu_list = list_spu_all_items.stream().collect(Collectors.groupingBy(OrderItemSale::getSpuId));

                ArrayList<OrderItemSale> list_spu_result = new ArrayList<>();//系列
                //货品类别数量
                itemSale_copy_parent.setGoodsCount(map_spu_list.size());
                BigDecimal goods_total_sum = BigDecimal.ZERO;
                BigDecimal goods_total_count = BigDecimal.ZERO;

                for (Map.Entry<Integer, List<OrderItemSale>> entry2 : map_spu_list.entrySet()) {
                    Integer goodsId = entry2.getKey();
                    List<OrderItemSale> list_spu_items = entry2.getValue();
                    OrderItemSale firstItem2 = list_spu_items.get(0);

                    // 排除自身，避免JSON无限递归----不要自己把自己添加到自己中
                    OrderItemSale itemSale_copy = new OrderItemSale();
//                    BeanUtils.copyProperties(firstItem2, itemSale_copy, "id");
                    BeanUtils.copyProperties(firstItem2, itemSale_copy );


                    //设置客户数
                    long count_customer = list_spu_items.stream().map(OrderItemSale::getCustomerId).distinct().count();
                    itemSale_copy.setCustomerCount(count_customer);
                    list_spu_items.forEach(item ->{
                        CustomerType customerType = customerTypeService.getById(itemSale_copy_parent.getCustTypeId());
                        if (customerType != null){
                            item.setCustTypeName(customerType.getName());
                        }
                    });
                    itemSale_copy.setList_children(list_spu_items);


                    list_spu_result.add(itemSale_copy);

                    // 计算汇总数据
                    BigDecimal customer_order_count = BigDecimal.ZERO;
                    BigDecimal customer_sum = BigDecimal.ZERO;
                    for (OrderItemSale item : list_spu_result) {
                        customer_order_count = customer_order_count.add(item.getOrderCount() != null ? item.getOrderCount() : BigDecimal.ZERO);
                        customer_sum = customer_sum.add(item.getItemSum() != null ? item.getItemSum() : BigDecimal.ZERO);
                    }
                    goods_total_sum = goods_total_sum.add(customer_sum);
                    goods_total_count = goods_total_count.add(customer_order_count);

                    itemSale_copy.setOrderCount(customer_order_count);
                    itemSale_copy.setItemSum(customer_sum);
                    itemSale_copy.setOrderReceiptCount(list_spu_result.size()); //单据数
                    //计算货品--客户下的---货品---客户下的---平均价格
                    itemSale_copy.setPrice(customer_sum.divide(customer_order_count, 2, RoundingMode.HALF_UP));

                }
                //计算货品下的平均价格
                itemSale_copy_parent.setPrice(goods_total_sum.divide(goods_total_count, 2, RoundingMode.HALF_UP));
                itemSale_copy_parent.setOrderCount(goods_total_count);
                itemSale_copy_parent.setItemSum(goods_total_sum);
                itemSale_copy_parent.setList_children(list_spu_result);
                list_result.add(itemSale_copy_parent);
            }
            //5.更换数据源
            page.setRecords(list_result);
            return Result.success(page);
        }else{
            return Result.success(new Page<>(currentPage, pageSize));
        }

    }
}
