package com.lans.scm.controller.mobile.xcx.info;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.Supplier;
import com.lans.scm.bean.User;
import com.lans.scm.common.RoleTags;
import com.lans.scm.common.SupplierType;
import com.lans.scm.service.SupplierService;
import com.lans.scm.service.UserService;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RequestMapping("xcx/info/role")
@RestController
public class RoleInfoController {

    @Autowired
    UserService userService;
    @Autowired
    SupplierService supplierService;

    @GetMapping("/queryZbCgy")
    public Result queryZbCgy(int uid,long goodsId){
        User user = userService.getById(uid);
        List<User> list_users = userService.getUsersByRole(RoleTags.CGY,user.getEnterpriseId());
        return  Result.success(list_users);

    }
    @GetMapping("/queryZbGYS")
    public Result queryZbGYS(int uid,long goodsId){
        User user = userService.getById(uid);
        List<Supplier> list = supplierService.list(new LambdaQueryWrapper<Supplier>()
                .eq(Supplier::getEnterpriseId, user.getEnterpriseId())
                .eq(Supplier::getType, SupplierType.ZB));
        return  Result.success(list);

    }
}
