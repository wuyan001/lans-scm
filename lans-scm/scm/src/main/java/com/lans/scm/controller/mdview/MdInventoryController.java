package com.lans.scm.controller.mdview;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("mdview/inventory")
public class MdInventoryController {
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    GoodstypeService goodstypeService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;

    @GetMapping("/listItems")
    public Result listItems() {
        User user = LansTools.getUser();
        Inventory inventory = inventoryService.getOneOpt(new QueryWrapper<Inventory>().eq("deptId", user.getMdId())).orElse(null);
        if (inventory != null){
            List<InventoryItems> list = inventoryItemsService.list(new QueryWrapper<InventoryItems>()
                    .eq("deptId", user.getMdId())
                    .eq("daycare", false)//过滤掉日配的货品

            );
            list.forEach(item -> {
                Goods goods = goodsService.getById(item.getGoodsId());
                if (goods == null) return;
                //仓库中的单位都是财务单位---也就是验收单位
//                Unit unit_weight = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.WEIGHT.getType());
                Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
                item.setGoodsName(goods.getName());
                item.setGoodsSpec(goods.getSpec());
                item.setGoodsUnit(unit_base.getName());
            });
            inventory.setList_items(list);
        }
        return Result.success(inventory);
    }

    /**
     * 领料单---出库
     */
    @PostMapping("/stockOut_md")
    @Transactional(rollbackFor = Exception.class)
    public  Result stockOut_md(@RequestBody Order order) throws Exception {
//        if (!order.isShipped()) {
        if (order.getOrderChukuId() == null) {
            //1.进行打印状态更新
            //todo 未知--需验证
//            order.setShipped(true);
            boolean b = orderService.updateById(order);
            //完成出库
            //3.对应的供应商是配送中心,那么仓库进行扣减----对应的供应商是普通供应商,普通供应现在还没有仓库管理

            for (OrderItem item : order.getList_items()) { //进行库存扣减

                //出库时,如果数量大于0,就进行比较,否则跳过
                if (Float.parseFloat(item.getActualCount()) == 0) {
                    continue;
                }
                InventoryItems inventoryItems = inventoryItemsService.getByGoodsId2(item.getGoodsId(), (int) order.getMdId());
                if (inventoryItems == null) {
                    throw new Exception(item.getGoodsName() + "不在仓库清单中");
                } else {
                    //进行扣减
                    String remain_count = new BigDecimal(inventoryItems.getCount()).subtract(new BigDecimal(item.getActualCount())).toPlainString();
                    if (Float.parseFloat(remain_count) < 0) {
                        throw new Exception(item.getGoodsName() + "库存量不足");
                    } else {
                        inventoryItems.setCount(remain_count);
                        //a.仓库更新
                        inventoryItemsService.updateById(inventoryItems);
                    }
                }
            }

        }
        return  Result.success();
    }

}
