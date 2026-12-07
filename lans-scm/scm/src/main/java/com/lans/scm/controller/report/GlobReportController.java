package com.lans.scm.controller.report;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.common.OrderType;
import com.lans.scm.common.SupplierType;
import com.lans.scm.json.InventoryReportArg;
import com.lans.scm.json.ReportInfoPojo;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.lang.model.type.UnionType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/glob/report")
public class GlobReportController {
    @Autowired
    DeptService deptService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    OrderService orderService;
    @Autowired
    GoodstypeService goodstypeService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    InventoryFlowService inventoryFlowService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    OrderItemService orderItemService;

    @GetMapping("/loadOptionInfos")
    public Result loadOptionInfos(){
        int enterPriseId = LansTools.getEnterPriseId();
        ReportInfoPojo bean = new ReportInfoPojo();
        //1.机构查询
        List<Dept> list_md = deptService.queryAllMDByEnterId(enterPriseId);
        Dept dept_pszx = deptService.getPszxDept(enterPriseId);
        Dept dept_jgzx = deptService.getByType(DeptType.ProcessingCenter, enterPriseId).get(0);
        //2.仓库
        List<Integer> list_md_ids = list_md.stream().map(Dept::getId).toList();
        if (!list_md_ids.isEmpty()){
            List<Inventory> list_inventory_mds = inventoryService.list(new LambdaQueryWrapper<Inventory>().in(Inventory::getDeptId, list_md_ids));
            bean.setList_inventory_mds(list_inventory_mds);
        }
        List<Inventory> list_inventory_pszx = inventoryService.list(new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeptId, dept_pszx.getId()));
        List<Inventory> list_inventory_jgzx = inventoryService.list(new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeptId, dept_jgzx.getId()));
        //3.货品类别
        List<Goodstype> list_goodsTypes = goodstypeService.list(new LambdaQueryWrapper<Goodstype>().eq(Goodstype::getEnterpriseId, enterPriseId));
       //4.供应商
        List<Supplier> list_suppliers = supplierService.list(new LambdaQueryWrapper<Supplier>().eq(Supplier::getEnterpriseId, enterPriseId));
        //门店的供应商
        List<Supplier> list_supplier_md = list_suppliers.stream().filter(supplier -> supplier.getType() == SupplierType.NORMAL || supplier.getType() == SupplierType.PSZX).toList();
        List<Supplier> list_supplier_pszx = list_suppliers.stream().filter(supplier -> supplier.getType() == SupplierType.ZB).toList();



        bean.setList_md(list_md);
        bean.getList_ps().add(dept_pszx);
        bean.getList_jgzx().add(dept_jgzx);
        bean.setList_inventory_pszx(list_inventory_pszx);
        bean.setList_inventory_jgzx(list_inventory_jgzx);
        bean.setList_goodsType(list_goodsTypes);
        bean.setList_suppliers_mds(list_supplier_md);
        bean.setList_suppliers_pszx(list_supplier_pszx);

        return Result.success(bean);
    }


    @PostMapping("/loadInventoryReport")
    public Result loadInventoryReport(@RequestParam("currentPage") int currentPage,@RequestParam("pageSize") int pageSize,@RequestBody  InventoryReportArg arg){
        int enterPriseId = LansTools.getEnterPriseId();
        String startDate = arg.getDateRange().get(0);
        String endDate = arg.getDateRange().get(1)+" 23:59:59";
        //显示实时的仓库
        LambdaQueryWrapper<InventoryItems> query = new LambdaQueryWrapper<InventoryItems>()
                .eq(InventoryItems::getEnterpriseId,enterPriseId)
                .eq(InventoryItems::isDaycare,false);//日配的不显示
        //机构
        if (arg.getDeptIds() != null && !arg.getDeptIds().isEmpty()){
            query.in(InventoryItems::getDeptId, arg.getDeptIds());
        }
        //仓库
        if (arg.getInventoryIds() != null && !arg.getInventoryIds().isEmpty()){
            query.in(InventoryItems::getInventoryId, arg.getInventoryIds());
        }
        //货品
        if (arg.getGoodsId() != null){
            query.eq(InventoryItems::getGoodsId, arg.getGoodsId());
        }
        //货品类别
        if (arg.getGoodsTypeIds() != null && !arg.getGoodsTypeIds().isEmpty()){
            String goodsTypeIds = arg.getGoodsTypeIds().stream().map(String::valueOf).collect(Collectors.joining(","));
//            query.exists("select 1 from goods g where g.id = goodsId and g.goodsTypeId in ("+goodsTypeIds+")");
            query.inSql(InventoryItems::getGoodsId,"select id from goods where goodsTypeId in ("+goodsTypeIds+")");
        }
        //单据类型--还有时间
        if (arg.getInventoryFlowTypes() != null && !arg.getInventoryFlowTypes().isEmpty()){

            String inventoryFlowTypes = arg.getInventoryFlowTypes().stream().map(String::valueOf).collect(Collectors.joining(","));
            query.apply("EXISTS (SELECT 1 FROM inventory_flow " +
                            "WHERE inventory_flow.createTime >= {0} " +
                            "AND inventory_flow.createTime <= {1} " +
                            "AND inventory_flow.inventoryItemId = inventory_items.id " +
                            "AND inventory_flow.type IN ({2}))",
                    startDate, endDate, inventoryFlowTypes);

    }

//        List<InventoryItems> list = inventoryItemsService.list(query);
        Page<InventoryItems> page = inventoryItemsService.page(new Page<>(currentPage, pageSize), query);
        List<InventoryItems> list = page.getRecords();
        for (InventoryItems item : list) {

            //机构、仓库
            Dept dept = deptService.getById(item.getDeptId());
            Inventory inventory = inventoryService.getById(item.getInventoryId());
            item.setInventoryName(inventory.getInventoryName());
            item.setDeptName(dept.getDeptName());
            //货品信息--类别
            Goods goods = goodsService.getById(item.getGoodsId());
            item.setGoodsName(goods.getName());
            item.setGoodsSpec(goods.getSpec());
            item.setGoodsCode(goods.getCode());
            Goodstype goodstype = goodstypeService.getById(goods.getGoodsTypeId());
            item.setGoodsType(goodstype.getName());
            //单位
//            Unit unit_weight = goodsUnitService.findUnitByType(item.getGoodsId(), GoodsUnitType.WEIGHT.getType());
//            item.setGoodsUnit(unit_weight.getName());


            Unit unit_base = goodsUnitService.findUnitByType(item.getGoodsId(), GoodsUnitType.BASE.getType());
            item.setGoodsUnit(unit_base.getName());

            //结存金额
            if (item.getCount() != null && item.getCostPrice() != null){
                String costMoney = new BigDecimal(item.getCount()).multiply(new BigDecimal(item.getCostPrice())).setScale(2, RoundingMode.DOWN).toPlainString();
                item.setCostMoney(costMoney);
            }


            //计算流水--出入库汇总数量---依据时间
            LambdaQueryWrapper<InventoryFlow> queryWrapper = new LambdaQueryWrapper<InventoryFlow>()
                    .eq(InventoryFlow::getInventoryItemId, item.getId());

            if (startDate.equals(endDate)){
                queryWrapper.eq(InventoryFlow::getCreateTime, startDate);
            }else{
                queryWrapper.between(InventoryFlow::getCreateTime, startDate, endDate);
            }

            if (arg.getInventoryFlowTypes() != null && !arg.getInventoryFlowTypes().isEmpty()) {
                queryWrapper.in(InventoryFlow::getType, arg.getInventoryFlowTypes());
            }

            List<InventoryFlow> list_flows = inventoryFlowService.list(queryWrapper);
            List<InventoryFlow> list_type_flows = new ArrayList<>();
            //依据流水类别进行分类
            Map<Integer, List<InventoryFlow>> map_flow_type_items = list_flows.stream().collect(Collectors.groupingBy(InventoryFlow::getType));
            for (Map.Entry<Integer, List<InventoryFlow>> entry : map_flow_type_items.entrySet()) {
                List<InventoryFlow> list_flow_type_items = entry.getValue();
                InventoryFlow flow_first = list_flow_type_items.get(0);
                //计算的是合计---数量的合计、金额
                BigDecimal bg_total_count = new BigDecimal("0");
                BigDecimal bg_total_money = new BigDecimal("0");
                for (InventoryFlow inventoryFlow : list_flow_type_items) {
                    bg_total_count = bg_total_count.add(new BigDecimal(inventoryFlow.getCount()));
                    BigDecimal bg_item_money = new BigDecimal(inventoryFlow.getPrice()).multiply(new BigDecimal(inventoryFlow.getCount()));
                    bg_total_money = bg_total_money.add(bg_item_money);
                }
                flow_first.setTotalCount(bg_total_count.toString());
                flow_first.setTotalMoney(bg_total_money.toString());
                list_type_flows.add(flow_first);
            }
            item.setList_type_flow(list_type_flows);
        }
        return Result.success(page);
    }


    @PostMapping("/loadPurchaseGoodsReport")
    public Result loadPurchaseGoodsReport(@RequestParam("currentPage") int currentPage,@RequestParam("pageSize") int pageSize,@RequestBody  InventoryReportArg arg) {
        int enterPriseId = LansTools.getEnterPriseId();
        String startDate = arg.getDateRange().get(0);
        String endDate = arg.getDateRange().get(1);
        LambdaQueryWrapper<OrderItem> query = new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderType, OrderType.CGYS)
                .eq(OrderItem::getEnterpriseId,enterPriseId)
                .orderByAsc(OrderItem::getPlainTime);
        if (startDate.equals(endDate)){
            query.like(OrderItem::getPlainTime,startDate);
        }else{
            query.between(OrderItem::getPlainTime,startDate,endDate);
        }

        //机构
        if (arg.getDeptIds() != null && !arg.getDeptIds().isEmpty()){
            query.in(OrderItem::getMdId, arg.getDeptIds());
        }
        //供应商
        if (arg.getSupplierIds() != null && !arg.getSupplierIds().isEmpty()){
            query.in(OrderItem::getSupplierId, arg.getSupplierIds());
        }
        //货品
        if (arg.getGoodsId() != null){
            query.eq(OrderItem::getGoodsId, arg.getGoodsId());
        }
        //货品类别
        if (arg.getGoodsTypeIds() != null && !arg.getGoodsTypeIds().isEmpty()){
            String goodsTypeIds = arg.getGoodsTypeIds().stream().map(String::valueOf).collect(Collectors.joining(","));
            query.inSql(OrderItem::getGoodsId,"select id from goods where goodsTypeId in ("+goodsTypeIds+")");
        }
        Page<OrderItem> page = orderItemService.page(new Page<>(currentPage, pageSize), query);
        List<OrderItem> list = page.getRecords();


        //统一查询订单
        Map<Long, Order> map_orderId_order = new HashMap<>();
        List<Long> list_orderIds = list.stream().map(OrderItem::getOrderId).distinct().toList();//去重
        if (!list_orderIds.isEmpty()){
            List<Order> list_orders = orderService.list(new LambdaQueryWrapper<Order>().in(Order::getId, list_orderIds));
            map_orderId_order = list_orders.stream().collect(Collectors.toMap(Order::getId, order -> order));
        }


        for (OrderItem orderItem : list) {
            //获取订单
            Order order = map_orderId_order.get(orderItem.getOrderId());
            orderItem.setDept_name(order.getDeptName());
            orderItem.setSupplierName(order.getSupplierName());
            orderItem.setOrderCode(order.getCode());
            //计算金额
            if (!StrUtil.isEmptyIfStr(orderItem.getActualPrice()) && !StrUtil.isEmptyIfStr(orderItem.getActualCount())){
                BigDecimal bg_money = new BigDecimal(orderItem.getActualCount()).multiply(new BigDecimal(orderItem.getActualPrice())).setScale(2, RoundingMode.DOWN);
                orderItem.setActualMoney(bg_money.toString());
            }
        }
        return Result.success(page);

    }
}
























