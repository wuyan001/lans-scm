package com.lans.scm.controller.psview;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.Dept;
import com.lans.scm.bean.OrderItem;
import com.lans.scm.bean.Supplier;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.OrderType;
import com.lans.scm.common.GoodsSourceType;
import com.lans.scm.json.mobile.OrderPojo;
import com.lans.scm.service.DeptService;
import com.lans.scm.service.OrderItemService;
import com.lans.scm.service.SupplierService;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderItemUtils;
import com.lans.scm.util.OrderUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RequestMapping("/psmd/purchase")
@RestController
public class MdPurchaseController {

    @Autowired
    OrderItemService orderItemService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    DeptService deptService;


    /**
     * 配送中心获取日采数据-----代送的就是日采
     */
    @GetMapping("/listRiCai")
    public Result listRiCai(String plainTime){
        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());
        List<OrderItem> list = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                .like(OrderItem::getPlainTime, plainTime)
                .eq(OrderItem::getSupplierId, supplier_pszx.getId())
                .eq(OrderItem::getGoodsSource, GoodsSourceType.EXTERPURCHASE) //获取代送数据---就是日采数据
                .eq(OrderItem::getOrderType, OrderType.SG));
        //TODO: 2024-12-30 15:00 金额不正确
        //获取直送的
        List<OrderPojo> list_result = orderItemService.buildZbGysPszxOrder(list);
        return  Result.success(list_result);
    }

    @RequestMapping("/getDateItemsBySupplierIdAndPlaintimePs")
    public Result getDateItemsBySupplierIdAndPlaintimePs( int supplierId2, String plainTime, String state) {

        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());
        List<OrderItem>  list_items = orderItemService.list(new QueryWrapper<OrderItem>()
                .eq("plainTime", plainTime)
                .eq("orderType", OrderType.SG)
                // 本身必须是配送中心的订单才可以再次---因为supplierId=0时，就会报错
                .eq("supplierId", supplier_pszx.getId())
                .eq("supplierId2", supplierId2));

        if (state.equals("1")) { //采购获取----已关单
            list_items = orderItemService.getWeightItems(list_items);
        } else if (state.equals("2")) {//采购获取---未关单
            list_items = orderItemService.getUnweightItems(list_items);
        }

        Supplier supplier_zb = supplierService.getById(supplierId2);

        //构建虚拟类
        OrderPojo bean = new OrderPojo();
        bean.setSupplierId2(supplierId2);
        bean.setSupplierName2(supplier_zb.getSupplierName());
        bean.setLinkman(supplier_zb.getLinkman());
        bean.setLinkmanmobile(supplier_zb.getMobile());
        bean.setPlainTime(plainTime);

        //品种
        long count_goods = list_items.stream().map(OrderItem::getGoodsId).distinct().count();
        bean.setCount_orderitem(count_goods+"");
        //金额---总部供应商的金额
        BigDecimal bg_zbgys_sum = OrderUtils.getOrderZbGysSum(list_items);
        bean.setSum(bg_zbgys_sum.toPlainString());


        BigDecimal bg_order_sum =new BigDecimal("0");
        List<OrderItem> list_items_result = new ArrayList<>();
        Map<Integer, List<OrderItem>> map_goodsId_list = list_items.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));
        for (List<OrderItem> list_order_items : map_goodsId_list.values()) {
            OrderItem orderItem = list_order_items.get(0);
            //订单量计算
            BigDecimal bg_order_count = OrderItemUtils.getItemsOrderCountWithRatio(list_order_items);
            orderItem.setOrderCount(bg_order_count.toPlainString());
            //金额计算
            BigDecimal sum_zb_gsy = OrderItemUtils.getItemZbOrderSumWithRatio(orderItem);
            orderItem.setSum(sum_zb_gsy.toPlainString());
            //订单金额
            bg_order_sum = bg_order_sum.add(sum_zb_gsy);
            //子ids
            String list_item_ids = list_order_items.stream().map(item -> item.getId() + "").collect(Collectors.joining(","));
            orderItem.setSubids(list_item_ids);

            list_items_result.add(orderItem);
        }

        //订单金额
        bean.setSum(bg_order_sum.toPlainString());
        bean.setList_orderitems(list_items_result);

        return Result.success(bean);

    }



    @GetMapping("/getCPList")
    public Result getCPList(String plainTime){
        Supplier supplier_pszx = supplierService.getPszx(LansTools.getEnterPriseId());
        List<OrderItem> list = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
                .like(OrderItem::getPlainTime, plainTime)
                .eq(OrderItem::getSupplierId, supplier_pszx.getId())
                .eq(OrderItem::getGoodsSource, GoodsSourceType.WAREHOUSE) //获取直送数据---就是仓配数据
                .eq(OrderItem::getOrderType, OrderType.SG));

        //都是配送中心的---需要以仓库作为主键
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);


        return  Result.success();

    }
}


























