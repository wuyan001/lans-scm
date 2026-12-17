package com.lans.scm.controller.sale;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/saleOut")
public class SaleOutController {
    @Autowired
    OrdersSaleOutinvService ordersSaleOutinvService;
    @Autowired
    OrderItemSaleinvoutService orderItemSaleinvoutService;
    @Autowired
    TaskSerialProductService taskSerialProductService;
    @Autowired
    OrderItemSaleService orderItemSaleService;
    @Autowired
    private OrdersSaleService ordersSaleService;


    @GetMapping("/list")
        public Result list(int currentPage, int pageSize, LocalDate startDate, LocalDate endDate) {
        LocalDate endDate2 = endDate.plusDays(1);//手动增加一天---因为createtime是datetime格式
        LambdaQueryWrapper<OrdersSaleOutinv> wrapper = new LambdaQueryWrapper<OrdersSaleOutinv>().eq(OrdersSaleOutinv::getEnterpriseId, LansTools.getEnterPriseId())
                .between(OrdersSaleOutinv::getCreateTime, startDate, endDate2).orderByDesc(OrdersSaleOutinv::getCreateTime);
        Page<OrdersSaleOutinv> page = ordersSaleOutinvService.page(new Page<>(currentPage, pageSize), wrapper);
//        page.getRecords().forEach(item -> {
//            //查询销售订单的单号
//            OrdersSale ordersSale = ordersSaleService.getById(item.getOrderSaleId());
//            item.setOrderSaleId();
//        });
        return Result.success(page);
    }

    @GetMapping("getWithItemsById")
    public Result getWithItemsById(long id){
        OrdersSaleOutinv order = ordersSaleOutinvService.getById(id);
        List<OrderItemSaleOut> list = orderItemSaleinvoutService.lambdaQuery().eq(OrderItemSaleOut::getOrderId, id).list();
        if (order != null){
            order.setList_items( list);
            //序列号查询展示
            for (OrderItemSaleOut itemSaleOut : list) {
                if (!StrUtil.isEmptyIfStr(itemSaleOut.getSerialCodeIds())){
                    List<TaskSerialProduct> list_serial_coces = taskSerialProductService.lambdaQuery()
                            .inSql(TaskSerialProduct::getId, itemSaleOut.getSerialCodeIds()).list();
                    //剔除已退货的序列号---原serialCodeIds保持不变
                    if (!StrUtil.isEmptyIfStr(itemSaleOut.getReturnSerialCodeIds())) {
                        Set<String> returned_ids = Arrays.stream(itemSaleOut.getReturnSerialCodeIds().split(","))
                                .map(String::trim).filter(StrUtil::isNotEmpty).collect(Collectors.toSet());
                        list_serial_coces = list_serial_coces.stream()
                                .filter(item -> !returned_ids.contains(String.valueOf(item.getId())))
                                .collect(Collectors.toList());
                    }
                    itemSaleOut.setList_serial_products(list_serial_coces);
                }
                //增加客户名称
                OrderItemSale itemSale = orderItemSaleService.getById(itemSaleOut.getSaleItemId());
                if (itemSale != null){
                    itemSaleOut.setCustomerName(itemSale.getCustomerName());
                    //因为有门店向总部采购---那么只有mdId
                    if (itemSale.getCustomerId() != null){
                        itemSaleOut.setCustomerId(Long.valueOf(itemSale.getCustomerId()));
                    }
                }
            }
        }
        return Result.success(order);
    }
}
