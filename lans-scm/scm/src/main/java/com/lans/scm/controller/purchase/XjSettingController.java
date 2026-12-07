package com.lans.scm.controller.purchase;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.PermTags;
import com.lans.scm.common.RoleTags;
import com.lans.scm.json.XjSettingPojo;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("xj")
public class XjSettingController {

    @Autowired
    DeptService deptService;
    @Autowired
    XjsettingService xjsettingService;
    @Autowired
    UserService userService;
    @Autowired
    UserRoleService userRoleService;
    @Autowired
    RoleService roleService;
    @Autowired
    PermissionService permissionService;
    @Autowired
    UserPermService userPermService;

    @GetMapping("list")
    public Result list(){
        int enterpriseId = LansTools.getUser().getEnterpriseId();
        List<XjSettingPojo> list_result = new ArrayList<>();


        //1.获取所有门店
        List<Dept> list_md = deptService.queryAllMDByEnterId(enterpriseId);
        //2.获取门店下关于询价的设置人员名单---需要有角色,需要有权限
        list_md.forEach(md ->{
            XjSettingPojo pojo = new XjSettingPojo();
            pojo.setMdId(md.getId());
            pojo.setMdName(md.getDeptName());

           List<Xjsetting> list_xj_settings =  xjsettingService.listByMdId(md.getId());


            List<Integer> list_uid_sp = list_xj_settings.stream().filter(item -> item.getType() == XjSettingPojo.type_sp).map(Xjsetting::getUid).toList();
            List<Integer> list_uid_gl = list_xj_settings.stream().filter(item -> item.getType() == XjSettingPojo.type_add).map(Xjsetting::getUid).toList();
            List<Integer> list_uid_ck = list_xj_settings.stream().filter(item -> item.getType() == XjSettingPojo.type_ck).map(Xjsetting::getUid).toList();

            pojo.setList_uid_sp(list_uid_sp);
            pojo.setList_uid_add(list_uid_gl);
            pojo.setList_uid_ck(list_uid_ck);

            if (!list_xj_settings.isEmpty()){
                Xjsetting xj_setting_first = list_xj_settings.get(0);
                pojo.setMfbj(xj_setting_first.isMfbj());
                pojo.setType(xj_setting_first.getType());
            }


            //当前门店下的所有用户--提取出来
            List<User> list_user = userService.list(new QueryWrapper<User>().eq("mdId", md.getId()));
            pojo.setList_md_users(list_user);
            list_result.add(pojo);


        });
         return  Result.success(list_result);
    }


    @PostMapping("saveOrUpdate")
    @Transactional
    public Result saveOrUpdate(@RequestBody XjSettingPojo pojo){

       // 删除用户的角色,删除用户的权限
        List<Xjsetting> list_old = xjsettingService.list(new QueryWrapper<Xjsetting>().eq("mdId", pojo.getMdId()));
        //获取询价员的角色id---有问题--应当限制企业
        Role role_xjy = roleService.getRoleByTag(RoleTags.XJY);
        //查询询价下的权限
        List<Permission> list_xj_perms = permissionService.list(new QueryWrapper<Permission>().likeRight("tag", PermTags.XJ_));
        String list_xj_permIds = list_xj_perms.stream().map(item -> item.getId() + "").collect(Collectors.joining(","));


        list_old.forEach(item ->{
            //1.删除用户的角色
             userRoleService.remove(new QueryWrapper<UserRole>().eq("userId", item.getUid()).eq("roleId",role_xjy.getId()));
            //2.删除用户关于询价的权限
             userPermService.remove(new QueryWrapper<UserPerm>().eq("userId", item.getUid()).inSql("permId", list_xj_permIds));
            //3.删除询价设置
            xjsettingService.removeById(item.getId());
        });
        //2.重新插入新的人员
        Permission perm_xj_sp = permissionService.getPermByTag(PermTags.XJ_SP);
        pojo.getList_uid_sp().forEach(uid ->{
            Xjsetting xjsetting = new Xjsetting();
            xjsetting.setMdId(pojo.getMdId());
            xjsetting.setUid(uid);
            xjsetting.setType(XjSettingPojo.type_sp);
            xjsetting.setMfbj(pojo.isMfbj());
            xjsettingService.save(xjsetting);

           //增加用户权限
            UserPerm userPerm = new UserPerm();
            userPerm.setUserId(uid);
            userPerm.setPermId(perm_xj_sp.getId());
            userPermService.save(userPerm);
        });
        Permission perm_xj_add = permissionService.getPermByTag(PermTags.XJ_ADD);
        pojo.getList_uid_add().forEach(uid ->{
            Xjsetting xjsetting = new Xjsetting();
            xjsetting.setMdId(pojo.getMdId());
            xjsetting.setUid(uid);
            xjsetting.setType(XjSettingPojo.type_add);
            xjsetting.setMfbj(pojo.isMfbj());
            xjsettingService.save(xjsetting);

            //增加用户权限
            UserPerm userPerm = new UserPerm();
            userPerm.setUserId(uid);
            userPerm.setPermId(perm_xj_add.getId());
            userPermService.save(userPerm);

        });
        //有角色就可以了,无需权限---查看询价
        pojo.getList_uid_ck().forEach(uid ->{
            Xjsetting xjsetting = new Xjsetting();
            xjsetting.setMdId(pojo.getMdId());
            xjsetting.setUid(uid);
            xjsetting.setType(XjSettingPojo.type_ck);
            xjsetting.setMfbj(pojo.isMfbj());
            xjsettingService.save(xjsetting);

        });

        //统一增加用户角色
        Set<Integer> list_uids = new HashSet<>();
        list_uids.addAll(pojo.getList_uid_add());
        list_uids.addAll(pojo.getList_uid_sp());
        list_uids.addAll(pojo.getList_uid_ck());
        list_uids.forEach(uid ->{
            //增加用户角色
            UserRole userRole = new UserRole();
            userRole.setRoleId(role_xjy.getId());
            userRole.setEnterpriseId(LansTools.getEnterPriseId());
            userRole.setUserId(uid);
            userRoleService.save(userRole);
        });





        return  Result.success();

    }
}
