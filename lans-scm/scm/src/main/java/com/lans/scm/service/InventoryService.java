package com.lans.scm.service;

import com.lans.scm.bean.Inventory;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
* @author HP
* @description 针对表【inventory】的数据库操作Service
* @createDate 2024-04-08 09:34:22
*/
public interface InventoryService extends IService<Inventory> {

    List<Inventory> listByDeptIdAndGoodsId(int deptId,int goodsId);


    List<Inventory> listByGoodsAndDeptIds(long goodsId, List<Integer> list_dept_ids);

}
