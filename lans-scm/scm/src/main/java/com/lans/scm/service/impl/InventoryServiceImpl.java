package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.Inventory;
import com.lans.scm.bean.InventoryItems;
import com.lans.scm.bean.TaskLlItem;
import com.lans.scm.service.InventoryItemsService;
import com.lans.scm.service.InventoryService;
import com.lans.scm.mapper.InventoryMapper;
import com.lans.scm.service.TaskLlItemService;
import com.lans.scm.util.LansTools;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
* @author HP
* @description 针对表【inventory】的数据库操作Service实现
* @createDate 2024-04-08 09:34:22
*/
@Service
public class InventoryServiceImpl extends ServiceImpl<InventoryMapper, Inventory>
    implements InventoryService{
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    TaskLlItemService taskLlItemService;


    @Override
    public List<Inventory> listByDeptIdAndGoodsId(int deptId, int goodsId) {
        LambdaQueryWrapper<Inventory> query = new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getDeptId,deptId)
                .exists("select 1 from inventory_items where inventory.id = inventory_items.inventoryId and inventory_items.goodsId ="+goodsId);
        return list(query);
    }

    @Override
    public List<Inventory> listByGoodsAndDeptIds(long goodsId, List<Integer> list_dept_ids) {
        LambdaQueryWrapper<Inventory> query = new LambdaQueryWrapper<Inventory>()
                .in(Inventory::getDeptId,list_dept_ids)
                .exists("select 1 from inventory_items where inventory.id = inventory_items.inventoryId and inventory_items.goodsId ="+goodsId);
        return list(query);
    }


}




