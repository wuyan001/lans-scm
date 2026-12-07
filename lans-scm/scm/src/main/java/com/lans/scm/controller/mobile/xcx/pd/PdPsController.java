package com.lans.scm.controller.mobile.xcx.pd;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.RoleTags;
import com.lans.scm.service.*;
import com.lans.scm.util.Result;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("xcx/pdps")
public class PdPsController {
    @Autowired
    InventoryService inventoryService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    DeptService deptService;
    @Autowired
    PdService pdService;
    @Autowired
    RoleService roleService;
    @Autowired
    PdItemService pdItemService;
    @Autowired
    UserService userService;
    @Autowired
    private UserRoleService userRoleService;

    /**
     * 获取配送中心的仓库
     */
    @GetMapping("/listInentoryPs")
    public Result listInentoryPs(int uid,int enterpriseId){
//        User user = userService.getById(uid);
        //加工中心与配送中心
        int deptType = DeptType.PSZX;
        List<String> list_roles = roleService.getStrRolesByUserId(uid);
        if (list_roles.contains(RoleTags.PSZX)){
            deptType = DeptType.PSZX;
        }else if (list_roles.contains(RoleTags.JGZX)){
            deptType = DeptType.ProcessingCenter;
        }
        //1.获取配送中心机构
        Dept dept_pszx = deptService.getByType(deptType, enterpriseId).get(0);
        List<Inventory> list = inventoryService.list(new QueryWrapper<Inventory>().eq("deptId", dept_pszx.getId()));
        list.forEach(inventory -> {
            long count = inventoryItemsService.count(new LambdaQueryWrapper<InventoryItems>().eq(InventoryItems::getInventoryId, inventory.getId()));
            inventory.setCount_items(count);
        });
//        List<Inventory> list_result = list.stream().filter(inventory -> inventory.getCount_items() > 0).toList();
//        return  Result.success(list_result);
        return  Result.success(list);
    }


    @GetMapping("/list")
    public Result list(int uid, int enterpriseId) {
        //1.获取配送中心机构
//        Dept dept_pszx = deptService.getByType(DeptType.PSZX, enterpriseId).get(0);
//        ArrayList<Pd> list_result = new ArrayList<>();
//        List<Inventory> list_inveoties = inventoryService.list(new QueryWrapper<Inventory>().eq("deptId", dept_pszx.getId()));

        User user = userService.getById(uid);
        //1.获取配送中心机构
        Dept dept = deptService.getById(user.getDeptId());
        ArrayList<Pd> list_result = new ArrayList<>();
        List<Inventory> list_inveoties = inventoryService.list(new QueryWrapper<Inventory>().eq("deptId", dept.getId()));

        if (list_inveoties.isEmpty()) {
            return Result.success(list_result);
        } else {
            list_inveoties.forEach(inventory -> {
                //每个仓库取5条数据
                List<Pd> list_pds = pdService.list(new LambdaQueryWrapper<Pd>().eq(Pd::getInventoryId, inventory.getId()).orderByDesc(Pd::getId).last("limit 5"));
                if (roleService.isRoleByUid(uid, RoleTags.PSZX) || roleService.isRoleByUid(uid,RoleTags.JGZX)) { //配送中心---依据每个人进行区分----配送中心与加工中心
                    list_pds.forEach(pd -> {
                        List<PdItem> list_items = pdItemService.list(new QueryWrapper<PdItem>().eq("pid", pd.getId()));
                        Map<Integer, List<PdItem>> map_pdUid_list_items = list_items.stream().collect(Collectors.groupingBy(PdItem::getPdUid));
                            for (Map.Entry<Integer, List<PdItem>> entry : map_pdUid_list_items.entrySet()) {
                                Integer pdUid = entry.getKey();
                                List<PdItem> list_pd_items = entry.getValue();
                                //虚拟构建盘点单
                                Pd pd_result = new Pd();
                                BeanUtils.copyProperties(pd, pd_result);
                                pd_result.setCount(list_pd_items.size());
                                pd_result.setPdUname(list_pd_items.get(0).getPdUname());
                                pd_result.setPdUid(pdUid);
                                pd_result.setList_items(list_pd_items);
                                //获取虚拟单的tag
                                pd_result.setTag(pd.getInventoryName()+"/"+list_pd_items.stream().map(PdItem::getTag).distinct().collect(Collectors.joining(",")));
                                //计算已盘点的数量
                                long count_pd = list_pd_items.stream().filter(item -> !StrUtil.isEmptyIfStr(item.getCountPd())).count();
                                pd_result.setCountPd((int) count_pd);
                                list_result.add(pd_result);
                            }
                    });
                } else {//库管员
                    for (Pd pd : list_pds) {
                            List<PdItem> list_self_items = pdItemService.list(new QueryWrapper<PdItem>().eq("pid", pd.getId()).eq("pdUid", uid));
                            if (list_self_items.isEmpty()){
                                continue;
                            }
                            //虚拟构建盘点单
                            Pd pd_result = new Pd();
                            BeanUtils.copyProperties(pd, pd_result);
                            pd_result.setCount(list_self_items.size());
                            pd_result.setPdUname(list_self_items.get(0).getPdUname());
                            pd_result.setPdUid(list_self_items.get(0).getPdUid());
                            pd_result.setList_items(list_self_items);
                            //获取虚拟单的tag
                            pd_result.setTag(pd.getInventoryName()+"/"+list_self_items.stream().map(PdItem::getTag).distinct().collect(Collectors.joining(",")));
                            //计算已盘点的数量
                            long count_pd = list_self_items.stream().filter(item -> !StrUtil.isEmptyIfStr(item.getCountPd())).count();
                            pd_result.setCountPd((int) count_pd);
                            list_result.add(pd_result);
                    }

                }


            });
        }
        return Result.success(list_result);
    }

}

















