package com.lans.scm.controller.mobile.xcx;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.Dept;
import com.lans.scm.bean.InventoryItems;
import com.lans.scm.bean.Role;
import com.lans.scm.bean.User;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.RoleTags;
import com.lans.scm.json.NoticeBean;
import com.lans.scm.service.*;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("xcx/notice")
public class NoticeXcxController {
    @Autowired
    DeptService deptService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    UserService userService;
    @Autowired
    RoleService roleService;

    @GetMapping("/list")
    public Result list(int uid) {
        List<NoticeBean> list = new ArrayList<>();
        User user = userService.getById(uid);
        List<Role> list_user_roles = roleService.getRolesByUserId(uid);
        List<String> list_user_roletags = list_user_roles.stream().map(Role::getTag).toList();
        if (list_user_roletags.contains(RoleTags.CSZ)){
             queryCkLow(user.getDeptId(),list);
        }else if (list_user_roletags.contains(RoleTags.PSZX)){
            queryCkLow(user.getDeptId(),list);
        }

        return  Result.success(list);

    }

    private  void queryCkLow(int deptId,List<NoticeBean> list){
        //2.查看仓库里货品
        List<InventoryItems> list_ck_notice = inventoryItemsService.list(new QueryWrapper<InventoryItems>()
                        .eq("deptId", deptId)
                        .isNotNull("yuzhi"))
                .stream().filter(item -> StrUtil.isEmptyIfStr(item.getCount()) || Float.parseFloat(item.getYuzhi()) > Float.parseFloat(item.getCount())).toList();
      if (!list_ck_notice.isEmpty()){
          NoticeBean notice = new NoticeBean();
          notice.setType("库存");
          notice.setContent("有"+list_ck_notice.size()+"条数据库存告急");
          list.add(notice);
      }
    }
}
