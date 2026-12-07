package com.lans.scm.mapper;

import com.lans.scm.bean.Inventory;
import com.lans.scm.bean.InventoryItems;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
* @author HP
* @description 针对表【inventory_goods】的数据库操作Mapper
* @createDate 2024-06-19 18:04:52
* @Entity com.lans.scm.bean.InventoryGoods
*/
public interface InventoryItemsMapper extends BaseMapper<InventoryItems> {
    @Select("SELECT * FROM inventory_items AS items LEFT JOIN inventory AS it ON it.id = items.inventoryId WHERE items.goodsId = #{goodsId} AND items.deptId = #{deptId}")
    List<InventoryItems> getByGoodsId(Integer goodsId, Integer deptId);

    @Select("SELECT * FROM inventory_items where inventoryId = #{inventoryId} and deptId = #{deptId}  and goodsId = #{goodsId}")
    List<InventoryItems> getByGoodsId(Integer inventoryId,Integer goodsId, Integer deptId);
}




