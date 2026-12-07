package com.lans.scm.controller.mdview;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequestMapping("/mdview/tuihuo")
@RestController
public class MdTuiHuoController {
    @Autowired
    OrdersreturnService orderReturnService;
    @Autowired
    UserService userService;
    @Autowired
    DeptService deptService;
    @Autowired
    OrderItemReturnService orderItemReturnService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    InventoryFlowService inventoryFlowService;
   @Autowired
   OrderChukuService orderChukuService;
   @Autowired
   GoodsService goodsService;
   @Autowired
   GoodsUnitService goodsUnitService;

    //厨师长登陆查看
    @GetMapping("/listTuiHuo")
    public Result listTuiHuo(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                             @RequestParam(name = "pageSize", defaultValue = "40") Long pageSize,
                             String startTime,
                             String endTime,
                             String supplierName) {
        User user = LansTools.getUser();
        LambdaQueryWrapper<OrdersReturn> queryWrapper = new LambdaQueryWrapper<OrdersReturn>().eq(OrdersReturn::getDeptId, user.getMdId());
        if (ObjectUtil.isNotEmpty(startTime) && ObjectUtil.isNotEmpty(endTime)) {
            //格式化时间
            if (!startTime.contains(" ")) {
                startTime = startTime + " 00:00:00";
            }
            if (!endTime.contains(" ")) {
                endTime = endTime + " 23:59:59";
            }

            if (startTime.equals(endTime)) {
                queryWrapper.like(OrdersReturn::getCreateTime, startTime); //包含即可
            } else {
                queryWrapper.ge(OrdersReturn::getCreateTime, startTime);
                queryWrapper.le(OrdersReturn::getCreateTime, endTime);
            }
        }

        if (!StrUtil.isEmptyIfStr(supplierName)) {
            queryWrapper.like(OrdersReturn::getSupplierName, supplierName);
        }
        Page<OrdersReturn> page = orderReturnService.page(new Page<>(currentPage, pageSize), queryWrapper);
        return Result.success(page);
    }


    @GetMapping("/getById")
    public Result getById(int orderId) {
        OrdersReturn ordersReturn = orderReturnService.getById(orderId);
        List<OrderItemReturn> list_items = orderItemReturnService.list(new LambdaQueryWrapper<OrderItemReturn>().eq(OrderItemReturn::getOrderId, orderId));
        ordersReturn.setList_items(list_items);
        return Result.success(ordersReturn);
    }

    @PostMapping("/saveOrUpdate")
    @Transactional(rollbackFor = Exception.class)
    public Result saveOrUpdate(@RequestBody OrdersReturn ordersReturn) {
        User user = userService.getById(ordersReturn.getUid());
        Dept dept_md = deptService.getById(user.getMdId());
        ordersReturn.setDeptId(dept_md.getId());
        ordersReturn.setEnterpriseId(user.getEnterpriseId());
        ordersReturn.setDeptName(dept_md.getDeptName());
        orderReturnService.saveOrUpdate(ordersReturn);
        for (OrderItemReturn item : ordersReturn.getList_items()) {
            item.setOrderId(ordersReturn.getId());
            orderItemReturnService.saveOrUpdate(item);
        }
        //应当来一个出库单
        orderChukuService.saveMdTuiHuoChuKuOrder(ordersReturn);

        return Result.success();
    }
}
