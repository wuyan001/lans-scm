package com.lans.scm.controller.supplier;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.service.SupplierService;
import com.lans.scm.service.SupplierTypeService;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/supplierType")
public class SupplierTypeController {
    @Autowired
    SupplierTypeService supplierTypeService;
    @Autowired
    SupplierService supplierService;

    @GetMapping("/list")
    public Result getList() {
        List<SupplierTypes> list = supplierTypeService.list(new LambdaQueryWrapper<SupplierTypes>().eq(SupplierTypes::getEnterpriseId, LansTools.getEnterPriseId()));
        return Result.success(list);
    }

    @PostMapping("/saveOrUpdate")
    @Transactional
    public Result saveOrUpdate(@RequestBody SupplierTypes supplierType) {
        supplierType.setEnterpriseId(LansTools.getEnterPriseId());
        supplierTypeService.saveOrUpdate(supplierType);

        if (supplierType.getParentId() == null || supplierType.getParentId() == 0){
            supplierType.setParentId(0);
            supplierType.setPath(supplierType.getId()+"");
        }else{ //有父类，那么就是父类的path跟上当前的id就可以
            SupplierTypes supplierType_parent = supplierTypeService.getOne(new LambdaQueryWrapper<SupplierTypes>().eq(SupplierTypes::getId, supplierType.getParentId()));
            supplierType.setPath(supplierType_parent.getPath()+","+supplierType.getId());
        }
        supplierTypeService.updateById(supplierType);


        return Result.success();
    }


    /**
     * 下方有子类别,有商品时,不可删除
     */
    @PostMapping("/delById")
    @Transactional
    public Result delById(@RequestBody SupplierTypes supplierType) {
        //1.下方还有类别时,不允许删除
        List<SupplierTypes> list_sub_goodsType = supplierTypeService.list(new LambdaQueryWrapper<SupplierTypes>().eq(SupplierTypes::getParentId, supplierType.getId()));
        if (list_sub_goodsType.isEmpty()) {
            List<Supplier> list_goods = supplierService.list(new LambdaQueryWrapper<Supplier>().eq(Supplier::getSupplierTypeId, supplierType.getId()));
            if (list_goods.isEmpty()) {
                return Result.success(supplierTypeService.removeById(supplierType.getId()));
            } else {
                return Result.error("下方有供应商,不可删除");
            }
        } else {
            return Result.error("下方有子类别,不可删除");

        }

    }
}
