package com.lans.scm.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.InventoryZy;
import com.lans.scm.bean.OrderItemPurchase;
import com.lans.scm.bean.OrderItemSale;
import com.lans.scm.bean.TaskLlItem;
import com.lans.scm.service.InventoryZyService;
import com.lans.scm.mapper.InventoryZyMapper;
import com.lans.scm.service.TaskLlItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author lsg
 * @description 针对表【inventory_zy】的数据库操作Service实现
 * @createDate 2026-04-07 15:32:18
 */
@Service
public class InventoryZyServiceImpl extends ServiceImpl<InventoryZyMapper, InventoryZy>
        implements InventoryZyService {

    @Autowired
    TaskLlItemService taskLlItemService;

    @Override
    public BigDecimal getZyCount(Integer goodsId) {
        List<InventoryZy> list = lambdaQuery().eq(InventoryZy::getGoodsId, goodsId).list();
        //销售mrp----发起采购的占用---发起生产的占用
        BigDecimal count_zy_sale_mrp = list.stream().map(InventoryZy::getCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);

        //还需要计算--生产中领用的数量---只是单独下的生产计划--然后进行了领用--领料时候需要依据这个进行领料--这个是物料的占用
//        List<TaskLlItem> list_zy_items = taskLlItemService.lambdaQuery()
//                .eq(TaskLlItem::getGoodsId, goodsId)
//                .gt(TaskLlItem::getZyCount, BigDecimal.ZERO).list();
//        BigDecimal count_zy_pretask_mrp = list_zy_items.stream().map(TaskLlItem::getZyCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
//        BigDecimal count_zy_total = count_zy_sale_mrp.add(count_zy_pretask_mrp);

        return count_zy_sale_mrp;
    }

    @Override
    public BigDecimal getZyCountSubSelfBySaleItems(Integer goodsId, List<OrderItemSale> list_goodsId_items) {
        //库存占用量  (需要减去自身占用的)
        List<InventoryZy> list_goods_zy = lambdaQuery().eq(InventoryZy::getGoodsId, goodsId).list();


        List<Long> list_sale_item_ids = list_goodsId_items.stream().map(OrderItemSale::getId).toList();







//        System.out.println("xxxxxxxxxxxxxxxxxxx:");
        List<OrderItemSale> list_sale_self_zy = list_goodsId_items.stream().filter(item -> !StrUtil.isEmptyIfStr(item.getInventoryZyIds())).toList();
        if (!list_sale_self_zy.isEmpty()) {
            List<Long> list_inventory_zy_ids = list_sale_self_zy.stream()
                    .flatMap(item -> Arrays.stream(item.getInventoryZyIds().split(",")))
                    .map(Long::parseLong)
                    .toList();
//            System.out.println("自身占用:"+list_sale_self_zy.stream().map(item -> ""+item).collect(Collectors.joining(",")));

            //出去自身占用的--剩下就是库存可用量
            list_goods_zy = list_goods_zy.stream().filter(item -> !list_inventory_zy_ids.contains(item.getId())).toList();

        }

        //库存的占用量-----减去自身后的占用量
        BigDecimal count_inventory_zy = list_goods_zy.stream().map(InventoryZy::getCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
//        BigDecimal count_inventory_available = inventoryCount.subtract(count_inventory_zy);
        return count_inventory_zy;
    }

    @Override
    public BigDecimal getZyCountSelfBySaleItems(Integer goodsId, List<OrderItemSale> list_goodsId_items) {
        List<OrderItemSale> list_sale_self_zy = list_goodsId_items.stream().filter(item -> !StrUtil.isEmptyIfStr(item.getInventoryZyIds())).toList();

        if (list_sale_self_zy.isEmpty()){
            return BigDecimal.ZERO;
        }else{
            List<Long> list_inventory_zy_ids = list_sale_self_zy.stream()
                    .flatMap(item -> Arrays.stream(item.getInventoryZyIds().split(",")))
                    .map(Long::parseLong)
                    .toList();
            List<InventoryZy> list_zy_self = lambdaQuery().in(InventoryZy::getId, list_inventory_zy_ids).list();
            BigDecimal count_inventory_zy = list_zy_self.stream().map(InventoryZy::getCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
            return count_inventory_zy;
        }
    }

    @Override
    public BigDecimal getZyCountSubSelfByTaskLlItem(TaskLlItem taskLlItem) {
        List<InventoryZy> list_zy_all = lambdaQuery().eq(InventoryZy::getGoodsId, taskLlItem.getGoodsId()).list();
        ArrayList<InventoryZy> list_zy_others = new ArrayList<>();
        for (InventoryZy item : list_zy_all) {
            if (!StrUtil.isEmptyIfStr(taskLlItem.getPtmId())) {
                if (!item.getPtmIds().contains(taskLlItem.getPtmId() + "")) {
                    list_zy_others.add(item);
                }
            } else {
                if (!item.getPtIds().contains(taskLlItem.getPtId() + "")) {
                    list_zy_others.add(item);
                }
            }
        }
        //总的有效占用量
        BigDecimal count_zy_all = list_zy_others.stream().map(item -> item.getCount()).reduce(BigDecimal.ZERO, BigDecimal::add);
        return count_zy_all;
    }

    @Override
    @Transactional
    public void subZyCountBySaleOutInv(OrderItemSale item_sale) {
        if (!StrUtil.isEmptyIfStr(item_sale.getInventoryZyIds())) {
            BigDecimal curr_inv_out_count = item_sale.getSuggestInvOutCount();
            //todo 这里有bug----比如订货量是10----总占用10----第一次出了3----第二次出了6--但是第二次需要关闭了,
            //todo 那么第一次出库时候,占用量减了3---第二次就要减10了----一共减了13个占用量--那么占用量就是错误的
            if (item_sale.isOutInvClosed()){
                curr_inv_out_count = item_sale.getOrderCount();
            }
            List<InventoryZy> list_self_zy = lambdaQuery().inSql(InventoryZy::getId, item_sale.getInventoryZyIds()).list();
            for (InventoryZy item_zy : list_self_zy) {
                if (curr_inv_out_count.compareTo(BigDecimal.ZERO) > 0) {
                    if (item_zy.getCount().compareTo(curr_inv_out_count) > 0) {//占用量大于当前的出库量
                        BigDecimal count_zy_remain = item_zy.getCount().subtract(curr_inv_out_count);
                        lambdaUpdate()
                                .set(InventoryZy::getCount, count_zy_remain)//更新占用量
                                .eq(InventoryZy::getId, item_zy.getId())
                                .update();
                        curr_inv_out_count = BigDecimal.ZERO;
                    } else {
                        curr_inv_out_count = curr_inv_out_count.subtract(item_zy.getCount());
                        removeById(item_zy.getId()); //移除掉当前的占用量
                    }
                }else{
                    return;
                }
            }

        }
    }

    @Override
    public void subZyCountByTaskLlOutInv(TaskLlItem llItem) {
        //库存占用量进行扣减
        if (llItem.getInventoryPickOutCount().compareTo(BigDecimal.ZERO) > 0) {  //排除报工扣减的
            List<InventoryZy> list_zy_self;
            if (!StrUtil.isEmptyIfStr(llItem.getPtmId())) {
                list_zy_self = lambdaQuery().eq(InventoryZy::getGoodsId, llItem.getGoodsId())
                        .apply("find_in_set({0},ptmIds) > 0", llItem.getPtmId()).list();
            } else {
                list_zy_self = lambdaQuery().eq(InventoryZy::getGoodsId, llItem.getGoodsId())
                        .apply("find_in_set({0},ptIds) > 0", llItem.getPtId()).list();
            }
            BigDecimal curr_inv_out_count = llItem.getInventoryPickOutCount();
            for (InventoryZy item_zy : list_zy_self) {
                //当前出了10个---当前占用量是20个

                if (curr_inv_out_count.compareTo(BigDecimal.ZERO) > 0) {
                    if (item_zy.getCount().compareTo(curr_inv_out_count) > 0) {//占用量大于当前的出库量
                        BigDecimal count_zy_remain = item_zy.getCount().subtract(curr_inv_out_count);
                        lambdaUpdate()
                                .set(InventoryZy::getCount, count_zy_remain)//更新占用量
                                .eq(InventoryZy::getId, item_zy.getId())
                                .update();
                        curr_inv_out_count = BigDecimal.ZERO;
                    //当前出了10个---当前占用量是4个
                    } else {
                        curr_inv_out_count = curr_inv_out_count.subtract(item_zy.getCount());
                        removeById(item_zy.getId()); //移除掉当前的占用量
                    }
                }

            }


        }
    }

}




