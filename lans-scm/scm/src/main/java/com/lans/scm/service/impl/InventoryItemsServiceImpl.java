package com.lans.scm.service.impl;

import cn.hutool.core.lang.Pair;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.*;
import com.lans.scm.mapper.DeptMapper;
import com.lans.scm.mapper.InventoryMapper;
import com.lans.scm.service.*;
import com.lans.scm.mapper.InventoryItemsMapper;
import com.lans.scm.util.CostPriceUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
* @author HP
* @description 针对表【inventory_goods】的数据库操作Service实现
* @createDate 2024-06-19 18:04:52
*/
@Service
public class InventoryItemsServiceImpl extends ServiceImpl<InventoryItemsMapper, InventoryItems>
    implements InventoryItemsService {
    @Autowired
    InventoryItemsMapper inventoryItemsMapper;
    @Autowired
    InventoryMapper inventoryMapper;
    @Autowired
    InventoryFlowService inventoryFlowService;
    @Autowired
    TaskLlItemService taskLlItemService;
    @Autowired
    DeptMapper deptMapper;



    @Override
    public List<InventoryItems> getByGoodsId(Integer goodsId, Integer deptId) {
        return  inventoryItemsMapper.getByGoodsId(goodsId, deptId);

    }

    @Override
    public List<InventoryItems> getByGoodsAndDeptIds(Integer goodsId, List<Integer> list_deptIds) {
        if (!list_deptIds.isEmpty()){
            List<InventoryItems> list = lambdaQuery().eq(InventoryItems::getGoodsId, goodsId).in(InventoryItems::getDeptId, list_deptIds).list();
            return  list;
        }
        return List.of();
    }

    @Override
    public List<InventoryItems> getByGoodsIdDepts2(Integer enterPriseId, Integer goodsId, int... deptTypes) {
        if (deptTypes != null && deptTypes.length > 0){
            //获取depts
            String deptTypes_str = Arrays.stream(deptTypes).distinct().mapToObj(String::valueOf).collect(Collectors.joining(","));
            List<Dept> list_depts = deptMapper.getByTypes(enterPriseId, deptTypes_str);
            List<Integer> list_dept_ids = list_depts.stream().map(Dept::getId).toList();
            if (!list_dept_ids.isEmpty()){
                List<InventoryItems> list = lambdaQuery().eq(InventoryItems::getGoodsId, goodsId).in(InventoryItems::getDeptId, list_dept_ids).list();
                return  list;
            }else{
                return  List.of();
            }
        }
        return List.of();
    }

    @Override
    public InventoryItems getByGoodsId2(Integer goodsId, Integer deptId) {
        List<InventoryItems> list = inventoryItemsMapper.getByGoodsId(goodsId, deptId);
        if(!list.isEmpty()){
            return list.get(0);
        }
        return null;
    }

    @Override
    public InventoryItems getByInventoryIdAndGoodsId( Integer inventoryId,Long goodsId) {
        List<InventoryItems> list = lambdaQuery().eq(InventoryItems::getGoodsId, goodsId).eq(InventoryItems::getInventoryId, inventoryId).list();
        if (!list.isEmpty()){
            return list.get(0);
        }
        return null;
    }


    @Override
    public Pair<BigDecimal,BigDecimal> updateAddCostPrice(InventoryItems inventoryItems, String newCount, String newPrice) {
        //只有入库需要计算---出库不需要计算

        //成本单价 = (成本单价*数量 + 当前商品价格*数量) / (数量+当前商品数量)
        //计算成本价格
        BigDecimal local_sum = new BigDecimal(inventoryItems.getCostPrice()).multiply(new BigDecimal(inventoryItems.getCount())).setScale(1, RoundingMode.HALF_UP);
        BigDecimal curr_item_sum = new BigDecimal(newPrice).multiply(new BigDecimal(newCount)).setScale(1, RoundingMode.HALF_UP);
        //总金额
        BigDecimal sum = local_sum.add(curr_item_sum);
        //总数量
        BigDecimal total_count = new BigDecimal(inventoryItems.getCount()).add(new BigDecimal(newCount)).setScale(2, RoundingMode.DOWN);
        //成本单价
        BigDecimal bg_cost;
        if (total_count.floatValue() != 0f){
            bg_cost = sum.divide(total_count, 2, RoundingMode.HALF_UP);
        }else{
            bg_cost = new BigDecimal(0);
        }
        return new Pair<BigDecimal,BigDecimal>(total_count, bg_cost);
    }

    @Override
    public Pair<BigDecimal, BigDecimal> updateSubtractCostPrice(InventoryItems inventoryItems, String newCount, String newPrice) {
        //只有入库需要计算---出库不需要计算

        //成本单价 = (成本单价*数量 + 当前商品价格*数量) / (数量+当前商品数量)
        //计算成本价格
        BigDecimal local_sum = new BigDecimal(inventoryItems.getCostPrice()).multiply(new BigDecimal(inventoryItems.getCount())).setScale(1, RoundingMode.HALF_UP);
        BigDecimal curr_item_sum = new BigDecimal(newPrice).multiply(new BigDecimal(newCount)).setScale(1, RoundingMode.HALF_UP);
        //总金额
        BigDecimal sum = local_sum.subtract(curr_item_sum);
        //总数量
        BigDecimal total_count = new BigDecimal(inventoryItems.getCount()).subtract(new BigDecimal(newCount)).setScale(2, RoundingMode.DOWN);
        BigDecimal bg_cost;
        if (total_count.floatValue() != 0f){
             bg_cost = sum.divide(total_count, 2, RoundingMode.HALF_UP);
        }else{
            bg_cost = new BigDecimal(0);
        }
        //成本单价
        return new Pair<BigDecimal,BigDecimal>(total_count, bg_cost);
    }

    @Override
    public void updateCountByMdTuiHuo(long mdId, OrderItemReturn item) throws RuntimeException{
        //1.获取门店下对应的仓库---退货
        List<InventoryItems> list = inventoryItemsMapper.getByGoodsId(item.getGoodsId(), (int) mdId);
        if (list.isEmpty()){
            throw  new RuntimeException("仓库中没有找到:"+item.getGoodsName()+",无法出库");
        }else{
            InventoryItems inventoryItem = list.get(0);
            //1.仓库更新
            Pair<BigDecimal, BigDecimal> bg_cout_cost = updateSubtractCostPrice(inventoryItem, item.getCount(), item.getPrice());
//            Pair<BigDecimal, BigDecimal> bg_cout_cost = CostPriceUtils.updateSubtractCostPrice(inventoryItem, item.getCount(), item.getPrice());
            float remain_count_f = bg_cout_cost.getKey().floatValue();
            float cost_price_f = bg_cout_cost.getValue().floatValue();

            //允许负库存
//            if (remain_count_f <0){
//                throw  new RuntimeException(item.getGoodsName()+"库存量不足,无法出库");
//            }
            //存储临时变量
            inventoryItem.setBeforeSoreCount(inventoryItem.getCount());
            inventoryItem.setBeforeCostPrice(inventoryItem.getCostPrice());

            inventoryItem.setCount(remain_count_f+"");
            inventoryItem.setCostPrice(cost_price_f+"");
            updateById(inventoryItem);
            //2.库存流水
            boolean b = inventoryFlowService.saveByTuiHuoItem(item, inventoryItem);


        }

    }

    @Override
    public void updateCountByMdPd(long inventoryItemId, PdItem pdItem) {
        InventoryItems inventoryItem = getById(inventoryItemId);
        //1.重新计算成本价与数量---只是改变了数量
        if (pdItem.isFirstSubmit()){ //如果是第一次盘点-----之前的数量,只保留最初的就可以
            inventoryItem.setBeforeSoreCount(inventoryItem.getCount());
        }
        inventoryItem.setBeforeCostPrice(inventoryItem.getCostPrice());
        //只是改变了数量-----成本价没有发生改变--所以不需要进行计算
        inventoryItem.setCount(pdItem.getCountPd());
        updateById(inventoryItem);//更新仓库中数量--------成本价什么的不进行改变
        //2.库存流水
        boolean b = inventoryFlowService.saveByPdItem(pdItem, inventoryItem);

    }

    @Override
    public void updateCountByMdYsRuKu(long mdId, OrderItemRuku itemRuku) {
//       List<Inventory> list_inventory =  inventoryMapper.getByDeptId(mdId);
//        Inventory inventory = list_inventory.get(0);

        Inventory inventory = inventoryMapper.getById(itemRuku.getInventoryId());//门店只有一个仓库--其实itemRuku中就有inventoryId了
        List<InventoryItems> list_inventory_items = inventoryItemsMapper.getByGoodsId(itemRuku.getInventoryId(),itemRuku.getGoodsId(), (int) mdId);
        InventoryItems inventoryItems = null;
        if (list_inventory_items.isEmpty()){
            inventoryItems = new InventoryItems();
            inventoryItems.setInventoryId(inventory.getId());
            inventoryItems.setGoodsId(Long.valueOf(itemRuku.getGoodsId()));
            inventoryItems.setDeptId(mdId);
            inventoryItems.setCount("0");
            inventoryItems.setEnterpriseId(inventory.getEnterpriseId());
            inventoryItems.setCostPrice("0");
        }else{
            inventoryItems = list_inventory_items.get(0);
        }

        inventoryItems.setDaycare(itemRuku.isDaycare()); //用来标记是否是空入空出的
        //临时变量
        inventoryItems.setBeforeSoreCount(inventoryItems.getCount());
        inventoryItems.setBeforeCostPrice(inventoryItems.getCostPrice());


        //1.仓库更新
        Pair<BigDecimal, BigDecimal> bg_cout_cost = updateAddCostPrice(inventoryItems, itemRuku.getCount(), itemRuku.getGoodsPrice());
        float remain_count_f = bg_cout_cost.getKey().floatValue();
        float cost_price_f = bg_cout_cost.getValue().floatValue();

        inventoryItems.setCount(remain_count_f+"");
        inventoryItems.setCostPrice(cost_price_f+"");
        saveOrUpdate(inventoryItems);
        //2.库存流水
        boolean b = inventoryFlowService.saveByYsRuKuItem(itemRuku, inventoryItems);

    }

    @Override
    public void updateCountByPszxYsRuKu(long deptId, OrderItemRuku itemRuku) {

        Inventory inventory = inventoryMapper.getById(itemRuku.getInventoryId());//配送中心有多个仓库--但是在pc上已选定使用哪个仓库了--其实itemRuku中就有inventoryId了
        List<InventoryItems> list_inventory_items = inventoryItemsMapper.getByGoodsId(itemRuku.getInventoryId(),itemRuku.getGoodsId(), (int) deptId);

        InventoryItems inventoryItems = null;
        if (list_inventory_items.isEmpty()){
            inventoryItems = new InventoryItems();
            inventoryItems.setInventoryId(inventory.getId());
            inventoryItems.setGoodsId(Long.valueOf(itemRuku.getGoodsId()));
            inventoryItems.setDeptId(deptId);
            inventoryItems.setCount("0");
            inventoryItems.setEnterpriseId(inventory.getEnterpriseId());
            inventoryItems.setCostPrice("0");
        }else{
            inventoryItems = list_inventory_items.get(0);

        }
//        inventoryItems.setDaycare(itemRuku.isDaycare()); //用来标记是否是空入空出的---配送中心的---不需要这个
        //临时变量
        inventoryItems.setBeforeSoreCount(inventoryItems.getCount());
        inventoryItems.setBeforeCostPrice(inventoryItems.getCostPrice());


        //1.仓库更新
        Pair<BigDecimal, BigDecimal> bg_cout_cost = updateAddCostPrice(inventoryItems, itemRuku.getCount(), itemRuku.getGoodsPrice());
        float remain_count_f = bg_cout_cost.getKey().floatValue();
        float cost_price_f = bg_cout_cost.getValue().floatValue();

        inventoryItems.setCount(remain_count_f+"");
        inventoryItems.setCostPrice(cost_price_f+"");
        saveOrUpdate(inventoryItems);
        //2.库存流水
        boolean b = inventoryFlowService.saveByYsRuKuItem(itemRuku, inventoryItems);
    }

    @Override
    public void updateCountByPszxYsChuKu(long deptId, OrderItemChuku itemChuku) {
        //要出库--库存中必须有？？？
        Inventory inventory = inventoryMapper.getById(itemChuku.getInventoryId());//门店只有一个仓库--其实itemRuku中就有inventoryId了
        List<InventoryItems> list_inventory_items = inventoryItemsMapper.getByGoodsId(itemChuku.getInventoryId(), itemChuku.getGoodsId(), (int) deptId);

        InventoryItems inventoryItems = null;
        if (list_inventory_items.isEmpty()){
            inventoryItems = new InventoryItems();
            inventoryItems.setInventoryId(inventory.getId());
            inventoryItems.setGoodsId(Long.valueOf(itemChuku.getGoodsId()));
            inventoryItems.setDeptId(deptId);
            inventoryItems.setCount("0");
            inventoryItems.setEnterpriseId(inventory.getEnterpriseId());
            inventoryItems.setCostPrice("0");
        }else{
            inventoryItems = list_inventory_items.get(0);

        }

        //临时变量
        inventoryItems.setBeforeSoreCount(inventoryItems.getCount());
        inventoryItems.setBeforeCostPrice(inventoryItems.getCostPrice());


        //1.仓库更新
        Pair<BigDecimal, BigDecimal> bg_cout_cost = updateSubtractCostPrice(inventoryItems, itemChuku.getCount(), itemChuku.getGoodsPrice());
        float remain_count_f = bg_cout_cost.getKey().floatValue();
        float cost_price_f = bg_cout_cost.getValue().floatValue();

        inventoryItems.setCount(remain_count_f+"");
        inventoryItems.setCostPrice(cost_price_f+"");
        saveOrUpdate(inventoryItems);
        //2.库存流水
        boolean b = inventoryFlowService.saveByYsChukuItem(itemChuku, inventoryItems);
    }

    @Override
    public void updateCountByMdYsAutoChuKu(long mdId, OrderItemChuku chukuItem) {
        List<InventoryItems> list_inventory_items = inventoryItemsMapper.getByGoodsId(chukuItem.getGoodsId(), (int) mdId);
        InventoryItems inventoryItems = list_inventory_items.get(0);
        //临时变量
        inventoryItems.setBeforeSoreCount(inventoryItems.getCount());
        inventoryItems.setBeforeCostPrice(inventoryItems.getCostPrice());

        //1.仓库更新
        Pair<BigDecimal, BigDecimal> bg_cout_cost = updateSubtractCostPrice(inventoryItems, chukuItem.getCount(), chukuItem.getGoodsPrice());
        float remain_count_f = bg_cout_cost.getKey().floatValue();
        float cost_price_f = bg_cout_cost.getValue().floatValue();

        inventoryItems.setCount(remain_count_f+"");
        inventoryItems.setCostPrice(cost_price_f+"");
        saveOrUpdate(inventoryItems);
        //2.库存流水
        boolean b = inventoryFlowService.saveByYsAutoChuKuItem(chukuItem, inventoryItems);
    }

    @Override
    public void updateCountByMdPick(long mdId, OrderItemChuku chukuItem) {
        List<InventoryItems> list_inventory_items = inventoryItemsMapper.getByGoodsId(chukuItem.getGoodsId(), (int) mdId);
        InventoryItems inventoryItems = list_inventory_items.get(0);
        //临时变量
        inventoryItems.setBeforeSoreCount(inventoryItems.getCount());
        inventoryItems.setBeforeCostPrice(inventoryItems.getCostPrice());

        //1.仓库更新
        Pair<BigDecimal, BigDecimal> bg_cout_cost = updateSubtractCostPrice(inventoryItems, chukuItem.getCount(), chukuItem.getGoodsPrice());
        float remain_count_f = bg_cout_cost.getKey().floatValue();
        float cost_price_f = bg_cout_cost.getValue().floatValue();

//        if (remain_count_f <0){
//            throw  new RuntimeException(chukuItem.getGoodsName()+"库存量不足,无法出库");
//        }

        inventoryItems.setCount(remain_count_f+"");
        inventoryItems.setCostPrice(cost_price_f+"");
        saveOrUpdate(inventoryItems);
        //2.库存流水
        boolean b = inventoryFlowService.saveByPickChuKuItem(chukuItem, inventoryItems);
    }


    @Override
    public BigDecimal getInventoryCount(int goodsId, int deptId) {
        BigDecimal count_total_inventory = new BigDecimal("0.0");
        List<InventoryItems> list_inventory_items = lambdaQuery().eq(InventoryItems::getGoodsId, goodsId).eq(InventoryItems::getDeptId, deptId).list();
        for (InventoryItems inventoryItems : list_inventory_items) {
            count_total_inventory = count_total_inventory.add(new BigDecimal(inventoryItems.getCount()));
        }
        return count_total_inventory;
    }

    @Override
    public BigDecimal getInventoryCountByDeptIds(int goodsId, List<Integer> list_deptIds) {
        BigDecimal count_total_inventory = new BigDecimal("0.0");
        List<InventoryItems> list_inventory_items = lambdaQuery().eq(InventoryItems::getGoodsId, goodsId).in(InventoryItems::getDeptId, list_deptIds).list();
        for (InventoryItems inventoryItems : list_inventory_items) {
            count_total_inventory = count_total_inventory.add(new BigDecimal(inventoryItems.getCount()));
        }
        return count_total_inventory;
    }

    @Override
    public BigDecimal getInventoryCount(int goodsId) {
        BigDecimal count_total_inventory = new BigDecimal("0.0");
        List<InventoryItems> list_inventory_items = lambdaQuery().eq(InventoryItems::getGoodsId, goodsId).list();
        for (InventoryItems inventoryItems : list_inventory_items) {
            count_total_inventory = count_total_inventory.add(new BigDecimal(inventoryItems.getCount()));
        }
        return count_total_inventory;
    }

}








































