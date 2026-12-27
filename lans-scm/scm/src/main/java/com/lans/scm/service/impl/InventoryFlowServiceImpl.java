package com.lans.scm.service.impl;

import cn.hutool.core.lang.Pair;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.*;
import com.lans.scm.common.InventoryFlowType;
import com.lans.scm.mapper.GoodsMapper;
import com.lans.scm.mapper.PdMapper;
import com.lans.scm.mapper.TaskMapper;
import com.lans.scm.service.GoodstypeService;
import com.lans.scm.service.InventoryFlowService;
import com.lans.scm.mapper.InventoryFlowMapper;
import com.lans.scm.service.InventoryItemsService;
import com.lans.scm.util.CostPriceUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * @author HP
 * @description 针对表【inventory_item_detail】的数据库操作Service实现
 * @createDate 2025-04-29 09:29:06
 */
@Service
public class InventoryFlowServiceImpl extends ServiceImpl<InventoryFlowMapper, InventoryFlow>
        implements InventoryFlowService {
//    private final InventoryItemsService inventoryItemsService;
//
//    public InventoryFlowServiceImpl(InventoryItemsService inventoryItemsService) {
//        this.inventoryItemsService = inventoryItemsService;
//    }

    @Autowired
    GoodsMapper goodsMapper;


    @Autowired
    PdMapper pdMapper;
    @Override
    public boolean saveByPdItem(PdItem item, InventoryItems inventoryItem) {
        //1.门店端

        InventoryFlow    detail = null;
        if (item.isFirstSubmit()) { //第一次盘点
            //1. 小程序上---对盘点单进行--数量修改时
                detail = new InventoryFlow();
            detail.setGoodsId(item.getGoodsId());
            detail.setGoodsName(item.getGoodsName());
            detail.setGoodsSpec(item.getGoodsSpec());

            detail.setGoodsUnit(item.getGoodsUnit());
            detail.setDaycare(inventoryItem.isDaycare());

            //数量----需要判断数量是增加了还是减少了
            detail.setCount(item.getCountPd());
            detail.setBeforeStoreCount(inventoryItem.getBeforeSoreCount());
            detail.setAfterStoreCount(inventoryItem.getCount());
            //单价
            detail.setPrice(inventoryItem.getCostPrice());
            detail.setBeforeCostPrice(inventoryItem.getCostPrice());
            detail.setAfterCostPrice(inventoryItem.getCostPrice());

            //其他
            detail.setInventoryId(inventoryItem.getInventoryId());
            detail.setInventoryItemId(inventoryItem.getId());
            detail.setType(InventoryFlowType.PD);
            detail.setItemId(item.getId());
            detail.setDeptId(inventoryItem.getDeptId()); //此处用门店id
        } else {//已进行过盘点--只是在更改盘点量而已
             detail = getOne(new LambdaQueryWrapper<InventoryFlow>().eq(InventoryFlow::getItemId, item.getId())
                    .eq(InventoryFlow::getType, InventoryFlowType.PD));
            //数量
            detail.setCount(item.getCountPd());
//            detail.setBeforeStoreCount(inventoryItem.getBeforeSoreCount()); //之前的数量只保留最初的即可
            detail.setAfterStoreCount(inventoryItem.getCount());
        }
        detail.setTriggerSource(item.getPdUname());//触发源
        Pd pd = pdMapper.getPdById(item.getPid());
        detail.setTriggerOrderCode(pd.getCode());
        detail.setInventoryName(item.getInventoryName());
        //货品类别
        Goods goods = goodsMapper.getById(inventoryItem.getGoodsId());
        detail.setEnterpriseId(goods.getEnterpriseId());

        detail.setGoodsTypeId(goods.getGoodsTypeId());
        detail.setGoodsCode(goods.getCode());
        return saveOrUpdate(detail);
    }

    @Override
    public boolean saveByTuiHuoItem(OrderItemReturn item, InventoryItems inventoryItem) {
        InventoryFlow flow = new InventoryFlow();
        flow.setGoodsId(Long.valueOf(item.getGoodsId()));
        flow.setGoodsName(item.getGoodsName());
        flow.setGoodsSpec(item.getGoodsSpec());
        flow.setGoodsUnit(item.getGoodsUnit()); //单位
        flow.setDaycare(inventoryItem.isDaycare());

        //数量
        flow.setCount(item.getCount());
        flow.setBeforeStoreCount(inventoryItem.getBeforeSoreCount());
        flow.setAfterStoreCount(inventoryItem.getCount());
        //价格
        flow.setBeforeCostPrice(inventoryItem.getBeforeCostPrice());
        flow.setAfterCostPrice(inventoryItem.getCostPrice());
        flow.setPrice(item.getPrice());
        //其他
        flow.setType(InventoryFlowType.TUIHUO);
        flow.setItemId(item.getId());
        flow.setInventoryId(inventoryItem.getInventoryId());
        flow.setInventoryItemId(inventoryItem.getId());

        flow.setDeptId(inventoryItem.getDeptId());
        //货品类别
        Goods goods = goodsMapper.getById(inventoryItem.getGoodsId());
        flow.setGoodsTypeId(goods.getGoodsTypeId());
        flow.setGoodsCode(goods.getCode());
        flow.setEnterpriseId(goods.getEnterpriseId());
        return save(flow);
    }

    @Override
    public boolean saveByYsRuKuItem(OrderItemRuku item, InventoryItems inventoryItem) {
        InventoryFlow flow = new InventoryFlow();
        flow.setGoodsId(Long.valueOf(item.getGoodsId()));
        flow.setGoodsName(item.getGoodsName());
        flow.setGoodsSpec(item.getGoodsSpec());
        flow.setGoodsUnit(item.getGoodsUnit()); //单位
        flow.setDaycare(inventoryItem.isDaycare());

        //数量
        flow.setCount(item.getCount());
        flow.setBeforeStoreCount(inventoryItem.getBeforeSoreCount());
        flow.setAfterStoreCount(inventoryItem.getCount());
        //价格
        flow.setBeforeCostPrice(inventoryItem.getBeforeCostPrice());
        flow.setAfterCostPrice(inventoryItem.getCostPrice());
        flow.setPrice(item.getGoodsPrice());
        //其他
        flow.setType(InventoryFlowType.YSRK);
        flow.setItemId(item.getId());
        flow.setInventoryId(inventoryItem.getInventoryId());
        flow.setInventoryItemId(inventoryItem.getId());

        flow.setDeptId(inventoryItem.getDeptId());
        //货品类别
        Goods goods = goodsMapper.getById(inventoryItem.getGoodsId());
        flow.setGoodsTypeId(goods.getGoodsTypeId());
        flow.setGoodsCode(goods.getCode());
        flow.setEnterpriseId(goods.getEnterpriseId());

        return save(flow);

    }



    @Override
    public boolean saveByYsAutoChuKuItem(OrderItemChuku item, InventoryItems inventoryItem) {
        InventoryFlow flow = new InventoryFlow();
        flow.setGoodsId(Long.valueOf(item.getGoodsId()));
        flow.setGoodsName(item.getGoodsName());
        flow.setGoodsSpec(item.getGoodsSpec());
        flow.setGoodsUnit(item.getGoodsUnit()); //单位
        flow.setDaycare(inventoryItem.isDaycare());

        //数量
        flow.setCount(item.getCount());
        flow.setBeforeStoreCount(inventoryItem.getBeforeSoreCount());
        flow.setAfterStoreCount(inventoryItem.getCount());
        //价格
        flow.setBeforeCostPrice(inventoryItem.getBeforeCostPrice());
        flow.setAfterCostPrice(inventoryItem.getCostPrice());
        flow.setPrice(item.getGoodsPrice());
        //其他
        flow.setType(InventoryFlowType.DayilCareChuku);
        flow.setItemId(item.getId());
        flow.setInventoryId(inventoryItem.getInventoryId());
        flow.setInventoryItemId(inventoryItem.getId());

        flow.setDeptId(inventoryItem.getDeptId());
        //货品类别
        Goods goods = goodsMapper.getById(inventoryItem.getGoodsId());
        flow.setGoodsTypeId(goods.getGoodsTypeId());
        flow.setGoodsCode(goods.getCode());
        flow.setEnterpriseId(goods.getEnterpriseId());

        return save(flow);
    }

    @Override
    public boolean saveByPickChuKuItem(OrderItemChuku item, Long itemId, InventoryItems inventoryItem) {
        InventoryFlow flow = new InventoryFlow();
        flow.setGoodsId(Long.valueOf(item.getGoodsId()));
        flow.setGoodsName(item.getGoodsName());
        flow.setGoodsSpec(item.getGoodsSpec());
        flow.setGoodsUnit(item.getGoodsUnit()); //单位
        flow.setDaycare(inventoryItem.isDaycare());

        //数量
        flow.setCount(item.getCount());
        flow.setBeforeStoreCount(inventoryItem.getBeforeSoreCount());
        flow.setAfterStoreCount(inventoryItem.getCount());
        //价格---领料单不管理价格,取仓库成本价
        flow.setBeforeCostPrice(inventoryItem.getBeforeCostPrice());
        flow.setAfterCostPrice(inventoryItem.getCostPrice());
        flow.setPrice(inventoryItem.getCostPrice());
        //其他---itemId指向 order_item_pick.id
        flow.setType(InventoryFlowType.PICK);
        flow.setItemId(itemId);
        flow.setInventoryId(inventoryItem.getInventoryId());
        flow.setInventoryItemId(inventoryItem.getId());
        flow.setDeptId(inventoryItem.getDeptId());

        //货品类别
        Goods goods = goodsMapper.getById(inventoryItem.getGoodsId());
        flow.setGoodsTypeId(goods.getGoodsTypeId());
        flow.setGoodsCode(goods.getCode());
        flow.setEnterpriseId(goods.getEnterpriseId());

        return save(flow);


    }

    @Override
    public boolean saveByPickReturnItem(OrderItemPickReturn itemReturn, OrdersPick pickOrder, InventoryItems inventoryItem) {
        InventoryFlow flow = new InventoryFlow();
        flow.setGoodsId(itemReturn.getGoodsId() == null ? null : Long.valueOf(itemReturn.getGoodsId()));
        flow.setGoodsName(itemReturn.getGoodsName());
        flow.setGoodsSpec(itemReturn.getGoodsSpec());
        flow.setGoodsUnit(itemReturn.getUnit()); //单位
        flow.setDaycare(inventoryItem.isDaycare());

        //数量
        flow.setCount(itemReturn.getCount());
        flow.setBeforeStoreCount(inventoryItem.getBeforeSoreCount());
        flow.setAfterStoreCount(inventoryItem.getCount());
        //价格---退料入库,成本价保持不变
        String costPrice = inventoryItem.getCostPrice();
        flow.setBeforeCostPrice(costPrice);
        flow.setAfterCostPrice(costPrice);
        flow.setPrice(costPrice);
        //其他---itemId指向 order_item_pick_return.id
        flow.setType(InventoryFlowType.PICKRETURN);
        flow.setTriggerSource(pickOrder == null ? null : pickOrder.getDeptName());
        flow.setTriggerOrderCode(pickOrder == null ? null : pickOrder.getCode());
        flow.setItemId(itemReturn.getId());
        flow.setInventoryId(inventoryItem.getInventoryId());
        flow.setInventoryItemId(inventoryItem.getId());
        flow.setDeptId(inventoryItem.getDeptId());

        //货品类别
        Goods goods = goodsMapper.getById(inventoryItem.getGoodsId());
        if (goods != null) {
            flow.setGoodsTypeId(goods.getGoodsTypeId());
            flow.setGoodsCode(goods.getCode());
            flow.setEnterpriseId(goods.getEnterpriseId());
        } else if (itemReturn.getEnterpriseId() != null) {
            flow.setEnterpriseId(itemReturn.getEnterpriseId());
        }
        return save(flow);
    }

    @Override
    public boolean saveBySaleOutItem(OrdersSaleOutinv order,OrderItemSaleOut item, InventoryItems inventoryItem) {
        String beforeCount = inventoryItem.getCount();
        BigDecimal afterCount = new BigDecimal(beforeCount).subtract(item.getInvOutCount());

        InventoryFlow flow = new InventoryFlow();
        flow.setGoodsId(Long.valueOf(item.getGoodsId()));
        flow.setGoodsName(item.getGoodsName());
        flow.setGoodsSpec(item.getGoodsSpec());
        flow.setGoodsUnit(item.getGoodsUnit()); //单位
        flow.setDaycare(inventoryItem.isDaycare());
        //数量
        flow.setCount(item.getInvOutCount().toPlainString());//当前销售出库的数量
        flow.setBeforeStoreCount(beforeCount);
        flow.setAfterStoreCount(afterCount.toPlainString());//剩余数量
        //价格
        String costPrice = inventoryItem.getCostPrice();
        flow.setBeforeCostPrice(costPrice);
        flow.setAfterCostPrice(costPrice);
        flow.setPrice(item.getPrice().toPlainString()); //当前销售出库的价格

        //其他
        flow.setType(InventoryFlowType.SALECHUKU);
        flow.setTriggerSource(item.getCustomerName());//触发源
        flow.setTriggerOrderCode(order.getCode());
        flow.setItemId(item.getId());
        flow.setInventoryId(inventoryItem.getInventoryId());
        flow.setInventoryItemId(inventoryItem.getId());
        flow.setDeptId(inventoryItem.getDeptId());//依附仓库
        flow.setInventoryName(item.getInventoryName());

        //货品类别
        Goods goods = goodsMapper.getById(inventoryItem.getGoodsId());
        flow.setGoodsTypeId(goods.getGoodsTypeId());
        flow.setGoodsCode(goods.getCode());
        flow.setEnterpriseId(goods.getEnterpriseId());

        return save(flow);
    }

    @Override
    public boolean saveByPurchaseItem(OrdersPurchase order,OrderItemPurchase item, InventoryItems inventoryItem) {
        String beforeCount = inventoryItem.getCount();


        //价格--数量---需要进行计算了
//        Pair<BigDecimal, BigDecimal> bg_cout_cost = CostPriceUtils.updateAddCostPrice(inventoryItem, item.getPurchaseCount().toPlainString(), item.getPrice().toPlainString());
        Pair<BigDecimal, BigDecimal> bg_cout_cost = CostPriceUtils.updateAddCostPrice(inventoryItem, item.getYsCount().toPlainString(), item.getPrice().toPlainString());

        BigDecimal remain_count = bg_cout_cost.getKey();
        BigDecimal cost_price = bg_cout_cost.getValue();

        InventoryFlow flow = new InventoryFlow();
        flow.setGoodsId(Long.valueOf(item.getGoodsId()));
        flow.setGoodsName(item.getGoodsName());
        flow.setGoodsSpec(item.getSpec());
        flow.setGoodsUnit(item.getUnit()); //单位
        flow.setDaycare(inventoryItem.isDaycare());
        //数量
//        flow.setCount(item.getPurchaseCount().toPlainString());//当前采购的数量
        flow.setCount(item.getYsCount().toPlainString());//当前采购的数量
        flow.setBeforeStoreCount(beforeCount);
        flow.setAfterStoreCount(remain_count.toPlainString());

//        String costPrice = inventoryItem.getCostPrice();
        flow.setBeforeCostPrice(inventoryItem.getCostPrice());
        flow.setAfterCostPrice(cost_price.toPlainString());
        flow.setPrice(item.getPrice().toPlainString());//当前采购的价格

        //其他
        flow.setType(InventoryFlowType.PURCHASERUKU);//采购入库
        flow.setTriggerSource(item.getSupplierName());//触发源
        flow.setTriggerOrderCode(order.getCode());
        flow.setItemId(item.getId());
        flow.setInventoryId(inventoryItem.getInventoryId());
        flow.setInventoryItemId(inventoryItem.getId());
        flow.setDeptId(inventoryItem.getDeptId());//依附仓库属性
        flow.setInventoryName(item.getInventoryName());

        //货品类别
        Goods goods = goodsMapper.getById(inventoryItem.getGoodsId());
        flow.setGoodsTypeId(goods.getGoodsTypeId());
        flow.setGoodsCode(goods.getCode());
        flow.setEnterpriseId(goods.getEnterpriseId());

        return save(flow);
    }

    @Override
    public boolean saveByTaskLlCkItem(Task task,TaskLlCkItem item, InventoryItems inventoryItem) {
        String beforeCount = inventoryItem.getCount();
        BigDecimal afterCount = new BigDecimal(beforeCount).subtract(item.getCount());

        InventoryFlow flow = new InventoryFlow();
        flow.setGoodsId(Long.valueOf(item.getGoodsId()));
        flow.setGoodsName(item.getGoodsName());
        flow.setGoodsSpec(item.getGoodsSpec());
        flow.setGoodsUnit(item.getGoodsUnit()); //单位
        flow.setDaycare(inventoryItem.isDaycare());
        //数量
        flow.setCount(item.getCount().toPlainString());//当前销售出库的数量
        flow.setBeforeStoreCount(beforeCount);
        flow.setAfterStoreCount(afterCount.toPlainString());//剩余数量
        //价格
        String costPrice = inventoryItem.getCostPrice();
        flow.setBeforeCostPrice(costPrice);
        flow.setAfterCostPrice(costPrice);
        flow.setPrice(costPrice); //---生产领料---保持不变就行了

        //其他
        flow.setType(InventoryFlowType.SCLLCK);
        //加工人
        flow.setTriggerSource(task.getWorkerName());//触发源
        flow.setTriggerOrderCode(task.getCode());
        flow.setItemId(Long.valueOf(item.getId()));
        flow.setInventoryId(inventoryItem.getInventoryId());
        flow.setInventoryItemId(inventoryItem.getId());
        flow.setDeptId(inventoryItem.getDeptId());//加工中心
        flow.setInventoryName(item.getInventoryName());

        //货品类别
        Goods goods = goodsMapper.getById(inventoryItem.getGoodsId());
        flow.setGoodsTypeId(goods.getGoodsTypeId());
        flow.setGoodsCode(goods.getCode());
        flow.setEnterpriseId(goods.getEnterpriseId());

        return save(flow);
    }

    @Override
    public boolean saveByTaskScRkItem(Task task,TaskScRk item, InventoryItems inventoryItem) {
        String beforeCount = inventoryItem.getCount();
        BigDecimal afterCount = new BigDecimal(beforeCount).add(item.getCount());


        //价格--数量---需要进行计算了
//        Pair<BigDecimal, BigDecimal> bg_cout_cost = CostPriceUtils.updateAddCostPrice(inventoryItem, item.getPurchaseCount().toPlainString(), item.getPrice().toPlainString());
//
//        BigDecimal remain_count = bg_cout_cost.getKey();
//        BigDecimal cost_price = bg_cout_cost.getValue();

        InventoryFlow flow = new InventoryFlow();
        flow.setGoodsId(item.getGoodsId());
        flow.setGoodsName(item.getGoodsName());
        flow.setGoodsSpec(item.getGoodsSpec());
        flow.setGoodsUnit(item.getGoodsUnit()); //单位
        flow.setDaycare(inventoryItem.isDaycare());
        //数量
        flow.setCount(item.getCount().toPlainString());//当前采购的数量
        flow.setBeforeStoreCount(beforeCount);
        flow.setAfterStoreCount(afterCount.toPlainString());

        String costPrice = inventoryItem.getCostPrice();
        flow.setBeforeCostPrice(costPrice);
        flow.setAfterCostPrice(costPrice);
        flow.setPrice(costPrice);//当前采购的价格

        //其他
        flow.setType(InventoryFlowType.SCRk);//采购入库
        flow.setTriggerSource(task.getWorkerName());//触发源
        flow.setTriggerOrderCode(task.getCode());

        flow.setItemId(item.getId());
        flow.setInventoryId(inventoryItem.getInventoryId());
        flow.setInventoryItemId(inventoryItem.getId());
        flow.setInventoryName(item.getInventoryName());

        flow.setDeptId(inventoryItem.getDeptId());//加工中心
        //货品类别
        Goods goods = goodsMapper.getById(inventoryItem.getGoodsId());
        flow.setGoodsTypeId(goods.getGoodsTypeId());
        flow.setGoodsCode(goods.getCode());
        flow.setEnterpriseId(goods.getEnterpriseId());

        return save(flow);
    }

    @Override
    public boolean saveBySaleReturnItem(OrdersSaleReturn order, OrderItemSaleReturn item, InventoryItems inventoryItem) {
        String beforeCount = inventoryItem.getCount();
        BigDecimal afterCount = new BigDecimal(beforeCount).add(item.getCount());

        InventoryFlow flow = new InventoryFlow();
        flow.setGoodsId(Long.valueOf(item.getGoodsId()));
        flow.setGoodsName(item.getGoodsName());
        flow.setGoodsSpec(item.getGoodsSpec());
        flow.setGoodsUnit(item.getGoodsUnit()); //单位
        flow.setDaycare(inventoryItem.isDaycare());

        //数量
        flow.setCount(item.getCount().toPlainString());//当前退货数量
        flow.setBeforeStoreCount(beforeCount);
        flow.setAfterStoreCount(afterCount.toPlainString());//入库后的数量
        //价格---退货入库---成本价保持不变
        String costPrice = inventoryItem.getCostPrice();
        flow.setBeforeCostPrice(costPrice);
        flow.setAfterCostPrice(costPrice);
        flow.setPrice(item.getPrice() == null ? costPrice : item.getPrice().toPlainString());//销售单价

        //其他
        flow.setType(InventoryFlowType.SALETUIHUO);
        flow.setTriggerSource(order.getCustomerName());//触发源
        flow.setTriggerOrderCode(order.getCode());
        flow.setItemId(item.getId());//退货详单id
        flow.setInventoryId(inventoryItem.getInventoryId());
        flow.setInventoryItemId(inventoryItem.getId());
        flow.setDeptId(inventoryItem.getDeptId());//入库仓库所属机构
        flow.setInventoryName(item.getInventoryName());

        //货品类别
        Goods goods = goodsMapper.getById(inventoryItem.getGoodsId());
        flow.setGoodsTypeId(goods.getGoodsTypeId());
        flow.setGoodsCode(goods.getCode());
        flow.setEnterpriseId(goods.getEnterpriseId());

        return save(flow);
    }

    @Override
    public boolean saveByLendOutItem(LendOrder order, LendOrderItem item, InventoryItems inventoryItem) {
        String beforeCount = inventoryItem.getCount();
        BigDecimal afterCount = new BigDecimal(beforeCount).subtract(item.getCount());

        InventoryFlow flow = new InventoryFlow();
        flow.setGoodsId(Long.valueOf(item.getGoodsId()));
        flow.setGoodsName(item.getGoodsName());
        flow.setGoodsSpec(item.getGoodsSpec());
        flow.setGoodsUnit(item.getGoodsUnit()); //单位
        flow.setDaycare(inventoryItem.isDaycare());

        //数量
        flow.setCount(item.getCount().toPlainString());//本次借出数量
        flow.setBeforeStoreCount(beforeCount);
        flow.setAfterStoreCount(afterCount.toPlainString());//借出后的数量
        //价格---借出单价为手工输入,成本价保持不变
        String costPrice = inventoryItem.getCostPrice();
        flow.setBeforeCostPrice(costPrice);
        flow.setAfterCostPrice(costPrice);
        flow.setPrice(item.getPrice() == null ? costPrice : item.getPrice().toPlainString());

        //其他
        flow.setType(InventoryFlowType.LENDCHUKU);
        flow.setTriggerSource(order.getCustomerName());//借给谁了
        flow.setTriggerOrderCode(order.getCode());
        flow.setItemId(item.getId());//借出详单id
        flow.setInventoryId(inventoryItem.getInventoryId());
        flow.setInventoryItemId(inventoryItem.getId());
        flow.setDeptId(inventoryItem.getDeptId());//借出仓库所属机构
        flow.setInventoryName(item.getInventoryName());

        //货品类别
        Goods goods = goodsMapper.getById(inventoryItem.getGoodsId());
        flow.setGoodsTypeId(goods.getGoodsTypeId());
        flow.setGoodsCode(goods.getCode());
        flow.setEnterpriseId(goods.getEnterpriseId());

        return save(flow);
    }

    @Override
    public boolean saveByLendReturnItem(LendOrder order, LendOrderItem item, InventoryItems inventoryItem) {
        String beforeCount = inventoryItem.getCount();
        BigDecimal afterCount = new BigDecimal(beforeCount).add(item.getCount());

        InventoryFlow flow = new InventoryFlow();
        flow.setGoodsId(Long.valueOf(item.getGoodsId()));
        flow.setGoodsName(item.getGoodsName());
        flow.setGoodsSpec(item.getGoodsSpec());
        flow.setGoodsUnit(item.getGoodsUnit()); //单位
        flow.setDaycare(inventoryItem.isDaycare());

        //数量
        flow.setCount(item.getCount().toPlainString());//本次归还数量
        flow.setBeforeStoreCount(beforeCount);
        flow.setAfterStoreCount(afterCount.toPlainString());//归还后的数量
        //价格---归还入库,成本价保持不变
        String costPrice = inventoryItem.getCostPrice();
        flow.setBeforeCostPrice(costPrice);
        flow.setAfterCostPrice(costPrice);
        flow.setPrice(item.getPrice() == null ? costPrice : item.getPrice().toPlainString());

        //其他
        flow.setType(InventoryFlowType.LENDRUKU);
        flow.setTriggerSource(order.getCustomerName());//借给谁了
        flow.setTriggerOrderCode(order.getCode());
        flow.setItemId(item.getId());//借出详单id
        flow.setInventoryId(inventoryItem.getInventoryId());
        flow.setInventoryItemId(inventoryItem.getId());
        flow.setDeptId(inventoryItem.getDeptId());//归还入库仓库所属机构
        flow.setInventoryName(item.getInventoryName());//各明细回归各自原借出仓库

        //货品类别
        Goods goods = goodsMapper.getById(inventoryItem.getGoodsId());
        flow.setGoodsTypeId(goods.getGoodsTypeId());
        flow.setGoodsCode(goods.getCode());
        flow.setEnterpriseId(goods.getEnterpriseId());

        return save(flow);
    }

    @Override
    public boolean saveByExchangeInItem(OrdersExchange order, OrderItemExchange item, InventoryItems inventoryItem) {
        String beforeCount = inventoryItem.getCount();
        BigDecimal afterCount = new BigDecimal(beforeCount).add(BigDecimal.ONE);

        InventoryFlow flow = new InventoryFlow();
        flow.setGoodsId(item.getOldGoodsId() == null ? null : Long.valueOf(item.getOldGoodsId()));
        flow.setGoodsName(item.getOldGoodsName());
        flow.setGoodsSpec(item.getOldGoodsSpec());
        flow.setGoodsUnit(item.getOldGoodsUnit());
        flow.setDaycare(inventoryItem.isDaycare());

        flow.setCount(BigDecimal.ONE.toPlainString());
        flow.setBeforeStoreCount(beforeCount);
        flow.setAfterStoreCount(afterCount.toPlainString());
        String costPrice = inventoryItem.getCostPrice();
        flow.setBeforeCostPrice(costPrice);
        flow.setAfterCostPrice(costPrice);
        flow.setPrice(item.getOldPrice() == null ? costPrice : item.getOldPrice().toPlainString());

        flow.setType(InventoryFlowType.EXCHANGEIN);
        flow.setTriggerSource(order.getCustomerName());
        flow.setTriggerOrderCode(order.getCode());
        flow.setItemId(item.getId());//换货详单id
        flow.setInventoryId(inventoryItem.getInventoryId());
        flow.setInventoryItemId(inventoryItem.getId());
        flow.setDeptId(inventoryItem.getDeptId());
        flow.setInventoryName(item.getOldInventoryName());

        Goods goods = goodsMapper.getById(inventoryItem.getGoodsId());
        if (goods != null) {
            flow.setGoodsTypeId(goods.getGoodsTypeId());
            flow.setGoodsCode(goods.getCode());
            flow.setEnterpriseId(goods.getEnterpriseId());
        } else {
            flow.setEnterpriseId(order.getEnterpriseId());
        }
        return save(flow);
    }

    @Override
    public boolean saveByExchangeOutItem(OrdersExchange order, OrderItemExchange item, InventoryItems inventoryItem) {
        String beforeCount = inventoryItem.getCount();
        BigDecimal afterCount = new BigDecimal(beforeCount).subtract(BigDecimal.ONE);

        InventoryFlow flow = new InventoryFlow();
        flow.setGoodsId(item.getGoodsId() == null ? null : Long.valueOf(item.getGoodsId()));
        flow.setGoodsName(item.getGoodsName());
        flow.setGoodsSpec(item.getGoodsSpec());
        flow.setGoodsUnit(item.getGoodsUnit());
        flow.setDaycare(inventoryItem.isDaycare());

        flow.setCount(BigDecimal.ONE.toPlainString());
        flow.setBeforeStoreCount(beforeCount);
        flow.setAfterStoreCount(afterCount.toPlainString());
        String costPrice = inventoryItem.getCostPrice();
        flow.setBeforeCostPrice(costPrice);
        flow.setAfterCostPrice(costPrice);
        flow.setPrice(item.getPrice() == null ? costPrice : item.getPrice().toPlainString());

        flow.setType(InventoryFlowType.EXCHANGEOUT);
        flow.setTriggerSource(order.getCustomerName());
        flow.setTriggerOrderCode(order.getCode());
        flow.setItemId(item.getId());//换货详单id
        flow.setInventoryId(inventoryItem.getInventoryId());
        flow.setInventoryItemId(inventoryItem.getId());
        flow.setDeptId(inventoryItem.getDeptId());
        flow.setInventoryName(item.getInventoryName());

        Goods goods = goodsMapper.getById(inventoryItem.getGoodsId());
        if (goods != null) {
            flow.setGoodsTypeId(goods.getGoodsTypeId());
            flow.setGoodsCode(goods.getCode());
            flow.setEnterpriseId(goods.getEnterpriseId());
        } else {
            flow.setEnterpriseId(order.getEnterpriseId());
        }
        return save(flow);
    }


}




