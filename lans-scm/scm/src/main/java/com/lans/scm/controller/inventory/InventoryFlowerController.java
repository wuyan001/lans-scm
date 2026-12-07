package com.lans.scm.controller.inventory;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.InventoryFlowType;
import com.lans.scm.common.OrderType;
import com.lans.scm.json.InventoryReportArg;
import com.lans.scm.service.*;
import com.lans.scm.util.CusPage;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("inventoryFlower")
public class InventoryFlowerController {
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    InventoryFlowService inventoryFlowService;


    @GetMapping("/listGoodsFlower_pszx")
    public Result listGoodsFlower_pszx(int inventoryItemId, int currentPage, int pageSize) {
//        List<FlowerBean> list_flowers = new ArrayList<>();
//        InventoryItems item = inventoryItemsService.getById(inventoryItemId);
//        //1.订单列表----出库/入库
//        List<OrderItem> list_flower_orderItems = orderItemService.list(new LambdaQueryWrapper<OrderItem>()
//                .eq(OrderItem::getGoodsId, item.getGoodsId())
//                .and(w -> w.eq(OrderItem::getOrderType, OrderType.CGYS).or().eq(OrderItem::getOrderType, OrderType.RK)));
//        //2.盘点单
//        List<PdItem> list_flower_pdItems = pdItemService.list(new LambdaQueryWrapper<PdItem>()
//                .eq(PdItem::getGoodsId, item.getGoodsId())
//                .isNotNull(PdItem::getCountPd) //盘点量，不为null的数据
//                .eq(PdItem::getInventoryId, item.getInventoryId()));
//
//        //3.合并
//        list_flower_orderItems.forEach(orderItem -> {
//            FlowerBean flowerBean = new FlowerBean();
//            flowerBean.setUpdateTime(DateUtils.date2string2(orderItem.getUpdateTime()));
////            flowerBean.setStoreCount(orderItem.getTempStoreCount());
//            int type = 0;
//            if (orderItem.getOrderType() == OrderType.CGYS) { //出库
//                type = FlowerBean.FlowerType.CK;
//                flowerBean.setCount(orderItem.getPsCount());
//            } else if (orderItem.getOrderType() == OrderType.RK) { //入库
//                type = FlowerBean.FlowerType.RK;
//                flowerBean.setCount(orderItem.getActualCount()); //入库
//            }
//            flowerBean.setType(type);
//            list_flowers.add(flowerBean);
//        });
//
//
//        list_flower_pdItems.forEach(pdItem -> {
//            FlowerBean flowerBean = new FlowerBean();
//            flowerBean.setUpdateTime(DateUtils.date2string2(pdItem.getUpdateTime()));
//            flowerBean.setCount(pdItem.getCountPd());
//            flowerBean.setStoreCount(pdItem.getCountPd());
//            flowerBean.setType(FlowerBean.FlowerType.PD);
//            list_flowers.add(flowerBean);
//        });
//        //4.将list_flower进行排序--依据更新时间倒序
//        list_flowers.sort((o1, o2) -> o2.getUpdateTime().compareTo(o1.getUpdateTime()));
//        //5.计算返回条目
//        int startIndex = (currentPage - 1) * pageSize;
//        int endIndex = startIndex + pageSize;
//        if (endIndex > list_flowers.size()) {
//            endIndex = list_flowers.size();
//        }
//        List<FlowerBean> list_records = list_flowers.subList(startIndex, endIndex);
//        CusPage<FlowerBean> cusPage = new CusPage<>();
//        cusPage.setCurrent(currentPage);
//        cusPage.setPages(list_flowers.size() % pageSize + 1);
//        cusPage.setRecords(list_records);
//        cusPage.setSize(pageSize);
//        cusPage.setTotal(list_flowers.size());
//        return Result.success(cusPage);

        return  Result.success();
    }

    @GetMapping("/listGoodsFlower_md")
    public Result listGoodsFlower_md(int inventoryItemId, int currentPage, int pageSize) {

        InventoryItems inventoryItems = inventoryItemsService.getById(inventoryItemId);
        LambdaQueryWrapper<InventoryFlow> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(InventoryFlow::getInventoryId, inventoryItems.getInventoryId())
                .eq(InventoryFlow::getInventoryItemId, inventoryItemId)
                .orderByAsc(InventoryFlow::getCreateTime);

        Page<InventoryFlow> page = inventoryFlowService.page(new Page<>(currentPage, pageSize), queryWrapper);
        return Result.success(page);
    }

    @GetMapping("/listGoodsFlowerByInventoryItemId")
    public Result listGoodsFlowerByInventoryItemId(int inventoryItemId,String startDate,String endDate, int currPage, int pageSize) {

        String endDate2 = endDate+" 23:59:59";
        InventoryItems inventoryItems = inventoryItemsService.getById(inventoryItemId);
        LambdaQueryWrapper<InventoryFlow> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(InventoryFlow::getInventoryId, inventoryItems.getInventoryId())
                .eq(InventoryFlow::getInventoryItemId, inventoryItemId)
                .between(InventoryFlow::getCreateTime, startDate, endDate2)
                .orderByAsc(InventoryFlow::getCreateTime);

        Page<InventoryFlow> page = inventoryFlowService.page(new Page<>(currPage, pageSize), queryWrapper);
        page.getRecords().forEach(flow->{
            String typeStr = InventoryFlowType.getType(flow.getType());
            flow.setTypeStr(typeStr);
        });
        //进行排序
        page.getRecords().sort((o1, o2) -> o2.getCreateTime().compareTo(o1.getCreateTime()));
        return Result.success(page);
    }


    @PostMapping("/loadInventoryFlows")
    public Result loadInventoryFlows(@RequestParam("currentPage") int currentPage, @RequestParam("pageSize") int pageSize, @RequestBody InventoryReportArg arg){
        int enterPriseId = LansTools.getEnterPriseId();
        String startDate = arg.getDateRange().get(0);
        String endDate = arg.getDateRange().get(1)+" 23:59:59";

        LambdaQueryWrapper<InventoryFlow> query = new LambdaQueryWrapper<InventoryFlow>()
                .between(InventoryFlow::getCreateTime, startDate, endDate) //时间使用了
                .eq(InventoryFlow::getEnterpriseId, enterPriseId)
                .orderByDesc(InventoryFlow::getId);//使用倒序
        //仓库
        if (arg.getInventoryIds() != null && !arg.getInventoryIds().isEmpty()){
            query.in(InventoryFlow::getInventoryId, arg.getInventoryIds());
        }
        //货品
        if (arg.getGoodsId() != null){
            query.eq(InventoryFlow::getGoodsId, arg.getGoodsId());
        }
        //货品类别
        if (arg.getGoodsTypeIds() != null && !arg.getGoodsTypeIds().isEmpty()){
            String goodsTypeIds = arg.getGoodsTypeIds().stream().map(String::valueOf).collect(Collectors.joining(","));
//            query.exists("select 1 from goods g where g.id = goodsId and g.goodsTypeId in ("+goodsTypeIds+")");
            query.inSql(InventoryFlow::getGoodsId,"select id from goods where goodsTypeId in ("+goodsTypeIds+")");
        }

        //单据类型--还有时间
        if (arg.getInventoryFlowTypes() != null && !arg.getInventoryFlowTypes().isEmpty()){
            query.in(InventoryFlow::getType, arg.getInventoryFlowTypes());
//            String inventoryFlowTypes = arg.getInventoryFlowTypes().stream().map(String::valueOf).collect(Collectors.joining(","));
//            query.apply("EXISTS (SELECT 1 FROM inventory_flow " +
//                            "WHERE inventory_flow.createTime >= {0} " +
//                            "AND inventory_flow.createTime <= {1} " +
//                            "AND inventory_flow.inventoryItemId = inventory_items.id " +
//                            "AND inventory_flow.type IN ({2}))",
//                    startDate, endDate, inventoryFlowTypes);
        }

        Page<InventoryFlow> page = inventoryFlowService.page(new Page<>(currentPage, pageSize), query);

        return  Result.success(page);
    }
}






















