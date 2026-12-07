package com.lans.scm.controller.system;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.Permission;
import com.lans.scm.bean.RolePerm;
import com.lans.scm.service.PermissionService;
import com.lans.scm.service.RolePermService;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("perm")
public class PermController {

    @Autowired
    PermissionService permissionService;
    @Autowired
    RolePermService rolePermService;


    @GetMapping("/list")
    public Result list(){
        return  Result.success(permissionService.list());
    }

    @GetMapping("/getPermListByRole")
    public Result getPermListByRole(Integer roleId){
        List<Permission> list_perms = permissionService.getPermListByRoleId(roleId);
        return  Result.success(list_perms);
    }


}
