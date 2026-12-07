package com.lans.scm.controller.system;

import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.RoleTags;
import com.lans.scm.comparator.UserComparator;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.apache.ibatis.annotations.Param;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("user")
public class UserController {
    @Autowired
    UserService userService;
    @Autowired
    UserRoleService userRoleService;
    @Autowired
    DeptService deptService;
    @Autowired
    RoleService roleService;
    @Autowired
    CgTemplateService cgTemplateService;
    @Autowired
    RolecateService rolecateService;
    @Autowired
    InventoryService inventoryService;



    @GetMapping("/page")
    public Result page(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                       @RequestParam(name = "pageSize", defaultValue = "10") Long pageSize,
                       String username, String nickname, Boolean enabled, Long deptId) {

        int enterPriseId = LansTools.getEnterPriseId();
        QueryWrapper<User> queryWrapper = new QueryWrapper<User>().eq("u.enterpriseId", enterPriseId);
        if (StrUtil.isNotBlank(username)) {
            queryWrapper.like("username", username);
        }
        if (StrUtil.isNotBlank(nickname)) {
            queryWrapper.like("nickname", nickname);
        }
        if (ObjectUtil.isNotEmpty(enabled)) {
            queryWrapper.eq("enabled", enabled);
        }
        if (ObjUtil.isNotNull(deptId)) {
            //获取下属部门
            List<Dept> list_sub_depts = deptService.queryAllSubDepts(deptId);
            //部门,应当将其下属部门也找出来
            queryWrapper.inSql("dept_id", list_sub_depts.stream().map(item -> item.getId()+"").collect(Collectors.joining(",")));
        }
        queryWrapper.eq("u.deleteStatus", 0);

        IPage<User> page = userService.listPage(new Page<>(currentPage, pageSize), queryWrapper);
        return Result.success(page);

    }

    @PostMapping("/saveOrUpdate")
    public Result saveOrUpdate(@RequestBody User user) {
          user.setEnterpriseId(LansTools.getEnterPriseId());
          //需要判断--当前user的门店Id是多少
        Dept dept = deptService.getById(user.getDeptId());
        //dept可能为null
        if (dept != null){
            if (dept.getType() == DeptType.MD){
                user.setMdId(dept.getId());
            }else if ( dept.getType() == DeptType.DK){
                Dept dept_md = deptService.queryUpperMD(dept.getId());
                user.setMdId(dept_md.getId());
            }
        }
        return Result.success(userService.saveOrUpdate(user));
    }


    @PostMapping("/delById")
    public Result delById(@RequestBody User user) {
        //1.删除用户时---需要将此用户的角色也删除,权限也删除,供货清单也删除,采购清单也删除,供应商门店也删除,询价组织管理也删除
        return Result.success(userService.removeById(user.getId()));
    }

    @PostMapping("/bindRoles")
    @Transactional
    public Result bindRoles(@RequestBody Map<String, Object> map) {
        int userId = (int) map.get("id");
        List<Integer> roles = (List<Integer>) map.get("roles");
        //先删除旧的权限绑定
        boolean remove = userRoleService.remove(new QueryWrapper<UserRole>().eq("userId", userId));
        int enterPriseId = LansTools.getEnterPriseId();
        //重新插入绑定
        List<UserRole> list = new ArrayList<>();
        roles.forEach(roleId -> {
            UserRole userRole = new UserRole();
            userRole.setRoleId(roleId);
            userRole.setEnterpriseId(enterPriseId);
            userRole.setUserId(userId);
            list.add(userRole);
        });
        userRoleService.saveBatch(list);
        return Result.success();

    }


    /**
     * 获取采购员
     */
    @GetMapping("/getUser_cg_pszx")
    public Result getUser_cg_pszx(){
        List<User> list_users = userService.getUsersByRole(RoleTags.CGY);
        Dept dept_cgzx = deptService.getByType(DeptType.CGZX, LansTools.getEnterPriseId()).get(0);
         list_users = list_users.stream().filter(user ->Objects.equals(user.getDeptId(), dept_cgzx.getId())).toList();
        list_users.forEach(user ->{
            user.setDeptName(dept_cgzx.getDeptName());
        });

        return  Result.success(list_users);
    }

    /**
     * 创建配送中心的采购---创建采购时,就创建模板
     */
    @PostMapping("/saveOrUpdate_cg_pszx")
    @Transactional
    public Result saveOrUpdate_cg_pszx(@RequestBody User user) {
        boolean isAdd = false;
        if (user.getId() ==null){
            isAdd = true;
        }
        int enterPriseId = LansTools.getEnterPriseId();
        user.setEnterpriseId(LansTools.getEnterPriseId());
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, enterPriseId).get(0);
        user.setDeptId(dept_pszx.getId());
         userService.saveOrUpdate(user);
          //2.给用户绑定角色---进入到这里的都是采购员--只需判断是增加修改即可
          if (isAdd){
              Role role_cgy = roleService.getRoleByTag(RoleTags.CGY);
              UserRole userRole = new UserRole();
              userRole.setUserId(user.getId());
              userRole.setRoleId(role_cgy.getId());
              userRole.setEnterpriseId(enterPriseId);
              userRoleService.save(userRole);

              //3.创建模板---创建采购时,就创建模板
              CgTemplate template = new CgTemplate();
              template.setCgId(user.getId());
              template.setName(user.getNickname()+"默认采购模板");
              template.setDeptId(dept_pszx.getId());
              cgTemplateService.save(template);
          }
        return Result.success();
    }


    @GetMapping("/getUserForPszx")
    public Result getUserForPszx(){
        //1.获取配送中心机构
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);
        List<User> list_user = userService.list(new LambdaQueryWrapper<User>().eq(User::getDeptId, dept_pszx.getId()));
        return  Result.success(list_user);
    }


    @GetMapping("/getUserByDeptId")
    public Result getUserByDeptId(int deptId,int type,int inventoryId){
        List<User> list = new ArrayList<>();
       if (type == DeptType.QY){
           int enterPriseId = LansTools.getEnterPriseId();
           Role role_qy = roleService.list(new LambdaQueryWrapper<Role>()
                   .eq(Role::getTag, RoleTags.QYGLY)).get(0); //肯定有
           UserRole userRole = userRoleService.list(new LambdaQueryWrapper<UserRole>().eq(UserRole::getRoleId, role_qy.getId()).eq(UserRole::getEnterpriseId, enterPriseId)).get(0);

            list = userService.list(new LambdaQueryWrapper<User>().eq(User::getId, userRole.getUserId()));
       }else if (type == DeptType.PSZX){
           int enterPriseId = LansTools.getEnterPriseId();
           Role role_pszx = roleService.list(new LambdaQueryWrapper<Role>()
                   .eq(Role::getTag, RoleTags.PSZX)).get(0);
           UserRole userRole = userRoleService.list(new LambdaQueryWrapper<UserRole>().eq(UserRole::getRoleId, role_pszx.getId()).eq(UserRole::getEnterpriseId, enterPriseId)).get(0);
          list = userService.list(new LambdaQueryWrapper<User>().eq(User::getId, userRole.getUserId()));
       }else if (type == DeptType.ProcessingCenter){//加工中心
           int enterPriseId = LansTools.getEnterPriseId();
           Dept dept_processcenter = deptService.getByType(DeptType.ProcessingCenter, enterPriseId).get(0);
           list = userService.list(new LambdaQueryWrapper<User>().eq(User::getDeptId, dept_processcenter.getId()));
       }else if (type == DeptType.ProcessingWorkshop){//加工车间---需要type和deptId
           list = userService.list(new LambdaQueryWrapper<User>()
                   .eq(User::getDeptId, deptId));
       }else if (type == DeptType.CGZX){
           int enterPriseId = LansTools.getEnterPriseId();
           Dept dept_cgzx = deptService.getByType(DeptType.CGZX, enterPriseId).get(0);
           list = userService.list(new LambdaQueryWrapper<User>().eq(User::getDeptId, dept_cgzx.getId()));
       } else if (inventoryId > 0){
           list = userService.list(new LambdaQueryWrapper<User>().eq(User::getInventoryId, inventoryId));
       }else if (deptId > 0){
           Dept dept = deptService.getById(deptId);
           if (dept.getType() == DeptType.MD){ //厨师长
                list = userService.list(new LambdaQueryWrapper<User>()
                       .eq(User::getDeptId, deptId));
           }else if (dept.getType() == DeptType.DK){
               list = userService.list(new LambdaQueryWrapper<User>()
                       .eq(User::getDeptId, deptId));
           }
       }
       //获取岗位
        list.forEach(user ->{
            List<Role> list_roles = roleService.getRolesByUserId(user.getId());
            if (!list_roles.isEmpty()){
                String roles = list_roles.stream().map(Role::getName).collect(Collectors.joining(","));
                user.setRoles_str(roles);
            }
        });

        return Result.success(list);

    }
    @GetMapping("/getJgzxUserByDeptId")
    public Result getJgzxUserByDeptId(int deptId){
        //1.如果选中的是加工中心--那么展示加工中心下所有车间的操作人
        int enterPriseId = LansTools.getEnterPriseId();
        Dept dept_jgzx = deptService.getByType(DeptType.ProcessingCenter, enterPriseId).get(0);
        List<User> list_user;
        if (deptId == dept_jgzx.getId() || deptId ==-1){
            //1.获取加工中心下所有车间
            List<Dept> list_depts = deptService.queryAllSubDepts(dept_jgzx.getId());
            List<Integer> list_dept_ids = list_depts.stream().map(Dept::getId).toList();
            list_user = userService.lambdaQuery().in(User::getDeptId, list_dept_ids).list();
        }else{
             list_user = userService.lambdaQuery().eq(User::getDeptId, deptId).list();
        }

        list_user.forEach(user ->{
            Dept dept = deptService.getById(user.getDeptId());
            user.setDeptName(dept.getDeptName());
        });

        return  Result.success(list_user);
    }

    @PostMapping("/updateUserInfo")
    public Result updateUserInfo(@RequestBody User user,@RequestParam("type") int type){
        user.setEnterpriseId(LansTools.getEnterPriseId());
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<User>()
                .eq(User::getUsername, user.getUsername());
        if(user.getId()>0){
            //1.先校验账号是否重复---但需要将自己排除掉
             queryWrapper.ne(User::getId, user.getId());
        }
        List<User> list_username_local = userService.list(queryWrapper);
        if (!list_username_local.isEmpty()){
            return Result.error("账号已存在,请重新创建");
        }

        //此处代码增加是----用于盘点时候使用--此处绑定机构----盘点依据机构获取人员
        if (type == DeptType.CK){  //关联listDeptTree这个接口---对应listDeptTree这个接口---给用户绑定deptId
            //仓库中的账号-----需要查询仓库
            Inventory inventory = inventoryService.getById(user.getInventoryId());
            if (inventory != null){
                user.setDeptId(inventory.getDeptId());
            }
        }

        if (user.getId() >0 ){
            userService.updateById(user);
        }else{ //新增用户与角色
            UserRole userRole = new UserRole();
            userRole.setEnterpriseId(LansTools.getEnterPriseId());
            if (type == DeptType.MD){
                user.setMdId(user.getDeptId());
                Role role = roleService.getRoleByTag(RoleTags.CSZ);
                userRole.setRoleId(role.getId());
            }else if (type == DeptType.DK){
                Role role = roleService.getRoleByTag(RoleTags.DKDHY);
                userRole.setRoleId(role.getId());
            }else if (type == DeptType.CK){
                Role role = roleService.getRoleByTag(RoleTags.CKGLY);
                userRole.setRoleId(role.getId());
            }else if (type == DeptType.CGZX){
                Role role = roleService.getRoleByTag(RoleTags.CGY);
                userRole.setRoleId(role.getId());
            }
//            else if (type == DeptType.ProcessingCenter){
//                Role role = roleService.getRoleByTag(RoleTags.JGZX);
//                userRole.setRoleId(role.getId());
//            }

            else if (type == DeptType.ProcessingWorkshop){
                Role role = roleService.getRoleByTag(RoleTags.JGCJ);
                userRole.setRoleId(role.getId());
            }
            if (user.getDeptId() < 0){
                user.setDeptId(null);
            }
            userService.save(user);
            userRole.setUserId(user.getId());
            userRoleService.save(userRole);
        }
        return  Result.success();
    }

}


















