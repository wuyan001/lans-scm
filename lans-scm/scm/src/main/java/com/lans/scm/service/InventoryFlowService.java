package com.lans.scm.service;

import com.lans.scm.bean.*;
import com.baomidou.mybatisplus.extension.service.IService;

/**
* @author HP
* @description 针对表【inventory_item_detail】的数据库操作Service
* @createDate 2025-04-29 09:29:06
*/
public interface InventoryFlowService extends IService<InventoryFlow> {
      public boolean saveByPdItem(PdItem item, InventoryItems inventoryItem);
      public boolean saveByTuiHuoItem(OrderItemReturn item, InventoryItems inventoryItem);
      public boolean saveByYsRuKuItem(OrderItemRuku item, InventoryItems inventoryItem);
      public boolean saveByYsAutoChuKuItem(OrderItemChuku item, InventoryItems inventoryItem);
      public boolean saveByPickChuKuItem(OrderItemChuku item, Long itemId, InventoryItems inventoryItem);
      //增加领料退料入库记录---itemId对应退料记录id
      public boolean saveByPickReturnItem(OrderItemPickReturn itemReturn, OrdersPick pickOrder, InventoryItems inventoryItem);

      //销售出库
      public boolean saveBySaleOutItem(OrdersSaleOutinv order,OrderItemSaleOut item, InventoryItems inventoryItem);
      //增加采购入库
      public boolean saveByPurchaseItem(OrdersPurchase order,OrderItemPurchase item, InventoryItems inventoryItem);
      //增加生产领料出库
      public boolean saveByTaskLlCkItem(Task task,TaskLlCkItem item, InventoryItems inventoryItem);
      //增加生产入库记录
      public boolean saveByTaskScRkItem(Task task,TaskScRk item, InventoryItems inventoryItem);
      //增加销售退货入库记录---itemId对应退货详单的id
      public boolean saveBySaleReturnItem(OrdersSaleReturn order, OrderItemSaleReturn item, InventoryItems inventoryItem);
      //增加借出出库记录---itemId对应借出详单的id
      public boolean saveByLendOutItem(LendOrder order, LendOrderItem item, InventoryItems inventoryItem);
      //增加借出归还入库记录---itemId对应借出详单的id
      public boolean saveByLendReturnItem(LendOrder order, LendOrderItem item, InventoryItems inventoryItem);
      //增加换货退回入库记录---itemId对应换货详单的id
      public boolean saveByExchangeInItem(OrdersExchange order, OrderItemExchange item, InventoryItems inventoryItem);
      //增加换货出库记录---itemId对应换货详单的id
      public boolean saveByExchangeOutItem(OrdersExchange order, OrderItemExchange item, InventoryItems inventoryItem);







}
