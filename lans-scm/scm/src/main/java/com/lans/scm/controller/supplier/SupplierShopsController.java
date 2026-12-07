package com.lans.scm.controller.supplier;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.lans.scm.bean.Dept;
import com.lans.scm.bean.Inventory;
import com.lans.scm.bean.SupplierShops;
import com.lans.scm.common.DeptType;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("supplierShops")
public class SupplierShopsController {
    @Autowired
    DeptService deptService;
    @Autowired
    SupplierShopsService supplierShopsService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    InventoryService inventoryService;


    @RequestMapping("/list")
    public Result list(int supplierId) {
        //获取所有门店
        List<Dept> list_mds = deptService.list(new QueryWrapper<Dept>().eq("type", DeptType.MD).eq("enterpriseId", LansTools.getEnterPriseId()));
        List<Integer> list_shopIds = supplierShopsService.list(new QueryWrapper<SupplierShops>().eq("supplierId", supplierId)).stream().map(SupplierShops::getShopid).toList();
        list_mds.forEach(shop -> shop.setBelong_supplier(list_shopIds.contains(shop.getId())));
        return Result.success(list_mds);
    }

    /**
     * 供应商绑定门店
     */
    @PostMapping("/bind")
    @Transactional
    public Result bind(@RequestParam("supplierId") int supplierId, @RequestBody List<Dept> list_depts) {
        //先都删除掉
        boolean remove = supplierShopsService.remove(new QueryWrapper<SupplierShops>().eq("supplierid", supplierId));
        list_depts.forEach(dept -> {
            SupplierShops bean = new SupplierShops(dept.getId(), supplierId);
            supplierShopsService.save(bean);
        });
        //未关闭详单----重新绑定供应商
//        supplierService.reBindOrderItemSupplierBySupplierId(supplierId);
        return Result.success();
    }
}
