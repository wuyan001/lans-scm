package com.lans.scm.controller.system;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.RoleTags;
import com.lans.scm.mapper.RoleMapper;
import com.lans.scm.service.*;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("role")
public class RoleController {

    @Autowired
    RoleService roleService;
    @Autowired
    RolePermService rolePermService;
    @Autowired
    PermissionService permissionService;
    @Autowired
    UserRoleService userRoleService;
    @Autowired
    RoleMapper roleMapper;
    @Autowired
    RolecateService rolecateService;


    @GetMapping("/page")
    public Result page(
            @RequestParam(name = "currentPage",defaultValue = "1") Long currentPage,
            @RequestParam(name = "pageSize",defaultValue = "10") Long pageSize
           ){

        QueryWrapper<Role> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("updateTime");
        Page<Role> page = roleService.page(new Page<>(currentPage, pageSize), wrapper);
        page.getRecords().forEach(role ->{



            //获取所属机构和类别
            if (role.getCateId()  != null && role.getCateId()>0){
                Rolecate roleCate = rolecateService.getById(role.getCateId());
                role.setCateName(roleCate.getName());
            }
            String   deptTypes =  role.getDeptTypes();

            if (!StrUtil.isEmptyIfStr(deptTypes)){
                List<Integer> list_depttyps = Arrays.stream(deptTypes.split(",")).map(Integer::parseInt).toList();
                 List<String> list_deptTypeTag = new ArrayList<>();
                for (Integer deptType : list_depttyps) {
                    if (deptType == DeptType.QY){
                        list_deptTypeTag.add("企业");
                    }else if (deptType == DeptType.PSZX){
                        list_deptTypeTag.add("配送中心");
                    }else if (deptType == DeptType.MD){
                        list_deptTypeTag.add("门店");
                    }else if (deptType == DeptType.DK){
                        list_deptTypeTag.add("档口");
                    }else if (deptType == DeptType.CK){
                        list_deptTypeTag.add("仓库");
                    }
                }
                if (!list_depttyps.isEmpty()){
                    String tags = String.join(",", list_deptTypeTag);
                    role.setDeptTypeTag(tags);
                   role.setDeptTypes_int(list_depttyps);

                }

            }

        });
        return Result.success(page);
    }

    @PostMapping("/saveOrUpdate")
    public Result saveOrUpdate(@RequestBody Role role){
        return Result.success(roleService.saveOrUpdate(role));
    }

    @PostMapping("/delById")
    public Result delById(@RequestBody Role role){
        return Result.success(roleService.removeById(role.getId()));
    }


    @PostMapping("/bindPerms")
    @Transactional
    public Result bindPerms(@RequestBody Map<String, Object> map){
        int roleId = (int) map.get("id");
        List<Integer> perms = (List<Integer>) map.get("perms");
        //先删除旧的权限绑定
        boolean remove = rolePermService.remove(new QueryWrapper<RolePerm>().eq("roleId", roleId));
        //重新插入绑定
        List<RolePerm> list = new ArrayList<>();
        perms.forEach(permId ->{
            Permission perm   = permissionService.getOne(new QueryWrapper<Permission>().eq("id", permId));
            if (perm.getType() == 1){ //普通权限---权限类别不准确
                RolePerm rolePerm = new RolePerm();
                rolePerm.setRoleId(roleId);
                rolePerm.setPermId(permId);
                list.add(rolePerm);
            }
        });
        rolePermService.saveBatch(list);
        return  Result.success();

    }

    @GetMapping("/list")
    public Result getRoleList(){
        List<Role> list = roleService.list(new LambdaQueryWrapper<Role>()
                .ne(Role::getTag, RoleTags.QYGLY)
                .ne(Role::getTag, RoleTags.SYS)
        );
        return Result.success(list);
    }

    @GetMapping("/getAllRoles")
    public Result getAllRoles(){
        return Result.success(roleService.list());
    }

    @GetMapping("/getSelectedRolesByMenuId")
    public Result getSelectedRolesByMenuId(Long menuId) {
        return Result.success(roleService.getSelectedRolesByMenuId(menuId));
    }

    @GetMapping("/getRolesByUserId")
    public Result getRolesByUserId(Long userId){
        List<UserRole> list_userRoles = userRoleService.list(new QueryWrapper<UserRole>().eq("userId", userId));
        List<Role> list_roles = new ArrayList<>();
        list_userRoles.forEach(userRole ->{
            Role role = roleService.getOne(new QueryWrapper<Role>().eq("id", userRole.getRoleId()));
            list_roles.add(role);
        });
        return  Result.success(list_roles);
    }


















}
