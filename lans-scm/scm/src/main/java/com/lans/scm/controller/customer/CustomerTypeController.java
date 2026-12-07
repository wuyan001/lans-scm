package com.lans.scm.controller.customer;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.lans.scm.bean.Customer;
import com.lans.scm.bean.CustomerType;
import com.lans.scm.service.CustomerService;
import com.lans.scm.service.CustomerTypeService;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/customerType")
public class CustomerTypeController {
    @Autowired
    CustomerTypeService customerTypeService;
    @Autowired
    CustomerService customerService;


    @GetMapping("/list")
    public Result getList() {
        List<CustomerType> list = customerTypeService.lambdaQuery().eq(CustomerType::getEnterpriseId, LansTools.getEnterPriseId()).list();
        return Result.success(list);
    }

    @PostMapping("/saveOrUpdate")
    @Transactional
    public Result saveOrUpdate(@RequestBody CustomerType customerType) {
        //1.将旧的goodstype查询出来
        CustomerType old_customertype = customerTypeService.getById(customerType.getId());
        customerType.setEnterpriseId(LansTools.getEnterPriseId());
        customerTypeService.saveOrUpdate(customerType);
        //将自己的id添加到path中-----

        if (customerType.getParentId() == null || customerType.getParentId() == 0){
            customerType.setParentId(0);
            customerType.setPath(customerType.getId()+"");
        }else{ //有父类，那么就是父类的path跟上当前的id就可以
            CustomerType customerType_parent = customerTypeService.getOne(new QueryWrapper<CustomerType>().eq("id", customerType.getParentId()));
            customerType.setPath(customerType_parent.getPath()+","+customerType.getId());
        }
        customerTypeService.updateById(customerType);

        //更新path层级---更新客户的层级
        if (old_customertype  != null){ //更新
            if (!old_customertype.getPath().equals(customerType.getPath())){ //说明层级变了--那么就修改goods
                customerService.update(new UpdateWrapper<Customer>().eq("custTypeId", customerType.getId())
                        .set("custTypePath", customerType.getPath()));
            }
        }
        return Result.success();
    }

    @PostMapping("/delById")
    @Transactional
    public Result delById(@RequestBody CustomerType customerType) {
        //1.下方还有类别时,不允许删除
        List<CustomerType> list_sub_goodsType = customerTypeService.list(new QueryWrapper<CustomerType>().eq("parentId", customerType.getId()));
        if (list_sub_goodsType.isEmpty()) {
            List<Customer> list_goods = customerService.list(new QueryWrapper<Customer>().eq("custTypeId", customerType.getId()));
            if (list_goods.isEmpty()) {
                return Result.success(customerTypeService.removeById(customerType.getId()));
            } else {
                return Result.error("下方有客户,不可删除");
            }
        } else {
            return Result.error("下方有子类别,不可删除");

        }

    }
}





































