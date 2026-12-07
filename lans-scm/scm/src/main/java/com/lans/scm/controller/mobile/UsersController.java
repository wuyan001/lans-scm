package com.lans.scm.controller.mobile;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.RoleType;
import com.lans.scm.common.SupplierType;
import com.lans.scm.json.mobile.UserInfoBean;
import com.lans.scm.service.*;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/mobile/user")
public class UsersController {
    @Autowired
    UserService userService;
    @Autowired
    DeptService deptService;
    @Autowired
    UserRoleService userRoleService;
    @Autowired
    RoleService roleService;
    @Autowired
    PermissionService permissionService;
    @Autowired
    RolePermService rolePermService;
    @Autowired
    SupplierService supplierService;



    @PostMapping("/login")
    public Result login(@RequestBody UserInfoBean userInfoBean) {
        //1.校验账号，密码
        User user = userService.getOne(new QueryWrapper<User>().eq("username", userInfoBean.getUserName()).eq("password", userInfoBean.getPassword()));
        if (ObjectUtil.isNotEmpty(user)){
            //将他的上级部门也查询出来
            UserInfoBean bean = new UserInfoBean();
            bean.setEnterpriseId(user.getEnterpriseId());
            //供应商的用户---deptid为null
           if (user.getDeptId() != null && user.getDeptId() != 0 ){
               Dept dept = deptService.getById(user.getDeptId());
               String fullDeptNames = deptService.queryFullDeptNames(user.getDeptId());
               bean.setFullDeptName(fullDeptNames);
               bean.setDeptName(dept.getDeptName());
               bean.setDeptId(user.getDeptId());
               //查询门店id
               Dept dept_md = deptService.queryUpperMD(user.getDeptId());
               if (dept_md != null){
                   bean.setMdId(dept_md.getId());
                   bean.setMdName(dept_md.getDeptName());
               }
           }
            bean.setNickname(user.getNickname());
            bean.setMobile(user.getMobile());
            bean.setUid(user.getId());
            if (user.getSupplierId() != null && user.getSupplierId() != 0){
                bean.setSupplierId(user.getSupplierId());
            }
            bean.setUserName(userInfoBean.getUserName());
            bean.setPassword(userInfoBean.getPassword());
            //获取角色
            List<Role> list_roles = new ArrayList<>();
            List<UserRole> list_userRoles = userRoleService.list(new QueryWrapper<UserRole>().eq("userId", user.getId()));
            list_userRoles.forEach(userRole ->{
                Role role = roleService.getOne(new QueryWrapper<Role>().eq("id", userRole.getRoleId()));
                list_roles.add(role);
            });
            bean.setList_roleTags(list_roles.stream().map(Role::getTag).collect(Collectors.toList()));
            //获取用户类型
            int roleType = roleService.getRoleTypeByUid(user.getId());
            bean.setRoleType(roleType);
            //供应商类型
            if (roleType == RoleType.GYS){
                Supplier supplier = supplierService.getByUid(user.getId());
                if (supplier != null){
                    bean.setSupplierType(supplier.getType());
                }
            }else if (roleType == RoleType.PSZX){
                bean.setSupplierType(SupplierType.PSZX);
            }
            //获取用户权限
            List<Permission> list_perms = permissionService.getPermListByUid(user.getId());
            bean.setList_permTags(list_perms.stream().map(Permission::getTag).collect(Collectors.toList()));
            return Result.success(bean);
        }else{
            return  Result.error("账号或密码错误");
        }
    }


}
