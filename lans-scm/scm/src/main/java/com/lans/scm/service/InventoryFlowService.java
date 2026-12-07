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
      public boolean saveByYsChukuItem(OrderItemChuku item, InventoryItems inventoryItem);
      public boolean saveByYsAutoChuKuItem(OrderItemChuku item, InventoryItems inventoryItem);
      public boolean saveByPickChuKuItem(OrderItemChuku item, InventoryItems inventoryItem);

      //销售出库
      public boolean saveBySaleOutItem(OrdersSaleOutinv order,OrderItemSaleOut item, InventoryItems inventoryItem);
      //增加采购入库
      public boolean saveByPurchaseItem(OrdersPurchase order,OrderItemPurchase item, InventoryItems inventoryItem);
      //增加生产领料出库
      public boolean saveByTaskLlCkItem(Task task,TaskLlCkItem item, InventoryItems inventoryItem);
      //增加生产入库记录
      public boolean saveByTaskScRkItem(Task task,TaskScRk item, InventoryItems inventoryItem);







}
