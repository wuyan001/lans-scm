package com.lans.scm.controller.syssetting;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.EnterpriseType;
import com.lans.scm.common.RoleTags;
import com.lans.scm.common.SupplierType;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("enterprise")
public class EnterpriseController {
    @Autowired
    EnterpriseService enterpriseService;
    @Autowired
    UserService userService;
    @Autowired
    RoleService roleService;
    @Autowired
    UserRoleService userRoleService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    DeptService deptService;

    @RequestMapping("list")
    public Result list() {
        return Result.success(enterpriseService.list());
    }

    @PostMapping("saveOrUpdate")
    @Transactional
    public Result saveOrUpdate(@RequestBody Enterprise enterprise) {
        boolean type_add = false;
        System.out.println("========================");
        System.out.println(enterprise);
        if (enterprise.getEnterpriseType() == null) {
            enterprise.setEnterpriseType(EnterpriseType.CANYIN);
        }
        enterpriseService.saveOrUpdate(enterprise);
        User user = userService.getById(enterprise.getUid());
        if (user == null) { //新增
            user = new User();
            type_add = true;
        }
        System.out.println(enterprise.getId());
        //1.增加,修改用户---企业的账号
        user.setEnabled(true);
        user.setEnterpriseId(enterprise.getId());
        user.setNickname(enterprise.getEnterpriseName());
        user.setUsername(enterprise.getAccount());
        user.setPassword(enterprise.getPassword());
        user.setMobile(enterprise.getMobile());
        userService.saveOrUpdate(user);
        //2.角色绑定---反向给企业绑定用户id
        if (type_add) {
            Role role = roleService.getOne(new QueryWrapper<Role>().eq("tag", RoleTags.QYGLY));
            UserRole userRole = new UserRole();
            userRole.setUserId(user.getId());
            userRole.setRoleId(role.getId());
            userRole.setEnterpriseId(enterprise.getId());
            userRoleService.save(userRole);





            //3.建立企业机构
            Dept dept_qy = new Dept();
            dept_qy.setType(DeptType.QY);
            dept_qy.setEnterpriseId(enterprise.getId());
            dept_qy.setDeptName(enterprise.getEnterpriseName());
            dept_qy.setParentId(0);
            deptService.save(dept_qy);


            //2.1 反向给企业绑定用户id---上述的user是企业管理员的账号---与机构id
            enterprise.setUid(user.getId());
            enterprise.setDeptId(dept_qy.getId());
            enterpriseService.updateById(enterprise);


            //建立采购中心机构
            Dept dept_cgzx = new Dept();
            dept_cgzx.setEnterpriseId(enterprise.getId());
            dept_cgzx.setDeptName(enterprise.getEnterpriseName()+"采购中心");
            dept_cgzx.setParentId(dept_qy.getId());
            dept_cgzx.setType(DeptType.CGZX);
            dept_cgzx.setStatus(1);
            deptService.save(dept_cgzx);


            //3.建立配送中心机构
            Dept dept_pszx = new Dept();
            dept_pszx.setDeptName(enterprise.getEnterpriseName()+"配送中心");
            dept_pszx.setEnterpriseId(enterprise.getId());
            dept_pszx.setType(DeptType.PSZX);
            dept_pszx.setStatus(1);
            dept_pszx.setDeleteStatus(0);
            dept_pszx.setParentId(dept_qy.getId());//绑定父级机构
            deptService.save(dept_pszx);







            //3.虚拟构建配送中心为供应商----------------配送中心的账号在供应商那里进行创建编辑
            Supplier supplier = new Supplier();
            supplier.setSupplierName(enterprise.getEnterpriseName()+"默认配送中心");
            supplier.setEnterpriseId(enterprise.getId());
            supplier.setType(SupplierType.PSZX);
            supplierService.save(supplier);



            //建立配送中心用户
            User user_pszx = new User();
            user_pszx.setSupplierId(supplier.getId());
            user_pszx.setNickname(enterprise.getEnterpriseName()+"配送中心默认账号");
            user_pszx.setEnterpriseId(enterprise.getId());
            user_pszx.setDeptId(dept_pszx.getId());
            userService.save(user_pszx);
            //建立配送中心角色绑定
            Role role_pszx = roleService.getOne(new QueryWrapper<Role>().eq("tag", RoleTags.PSZX));
            UserRole userRole_pszx = new UserRole();
            userRole_pszx.setUserId(user_pszx.getId());
            userRole_pszx.setRoleId(role_pszx.getId());
            userRole_pszx.setEnterpriseId(enterprise.getId());
            userRoleService.save(userRole_pszx);






            //4.给配送中心,创建仓库-----库管员的账号，在仓库那里进行创建编辑
            String ckName = enterprise.getEnterpriseName()+"配送中心默认仓库";
            Inventory inventory = new Inventory();
            inventory.setInventoryName(ckName);
            inventory.setDeptId(dept_pszx.getId());//dept为配送中心
            inventory.setEnterpriseId(enterprise.getId());
//            inventory.setDcId(supplier.getId());
            inventoryService.save(inventory);




            //5.建立加工中心
            Dept dept_processing_center = new Dept();
            dept_processing_center.setDeptName(enterprise.getEnterpriseName()+"加工中心");
            dept_processing_center.setEnterpriseId(enterprise.getId());
            dept_processing_center.setType(DeptType.ProcessingCenter);
            dept_processing_center.setStatus(1);
            dept_processing_center.setDeleteStatus(0);
            dept_processing_center.setParentId(dept_qy.getId());//绑定父级机构
            deptService.save(dept_processing_center);


            //建立加工中心用户
            User user_process_center = new User();
            user_process_center.setNickname(enterprise.getEnterpriseName()+"加工中心默认账号");
            user_process_center.setEnterpriseId(enterprise.getId());
            user_process_center.setDeptId(dept_processing_center.getId());
            userService.save(user_process_center);
            //建立配送中心角色绑定
            Role role_processcenter = roleService.getOne(new QueryWrapper<Role>().eq("tag", RoleTags.JGZX));
            UserRole userRole_processcener = new UserRole();
            userRole_processcener.setUserId(user_process_center.getId());
            userRole_processcener.setRoleId(role_processcenter.getId());
            userRole_processcener.setEnterpriseId(enterprise.getId());
            userRoleService.save(userRole_processcener);
            //给加工中心,创建仓库-----库管员的账号，在仓库那里进行创建编辑
            String ckName2 = enterprise.getEnterpriseName()+"加工中心默认仓库";
            Inventory inventory2 = new Inventory();
            inventory2.setInventoryName(ckName2);
            inventory2.setDeptId(dept_processing_center.getId());//绑定加工中心
            inventory2.setEnterpriseId(enterprise.getId());
            inventoryService.save(inventory2);



        }
        return Result.success();
    }


    @GetMapping("getQiYe")
    public Result getQiYe(){
        int enterPriseId = LansTools.getEnterPriseId();
        Enterprise enterprise = enterpriseService.getById(enterPriseId);
        return Result.success(enterprise);
    }

    @PostMapping("update")
    public Result update(@RequestBody Enterprise enterprise){
        boolean update = enterpriseService.update(new LambdaUpdateWrapper<Enterprise>()
                .eq(Enterprise::getId, enterprise.getId())
                .set(Enterprise::getEnterpriseName, enterprise.getEnterpriseName()));

        //dept也同步进行修改？？？
        boolean update1 = deptService.lambdaUpdate().eq(Dept::getEnterpriseId, enterprise.getId())
                .eq(Dept::getType, DeptType.QY)
                .set(Dept::getDeptName, enterprise.getEnterpriseName()).update();


        return  Result.success();
    }
}
