package com.lans.scm.controller.psview;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lans.scm.bean.Dept;
import com.lans.scm.bean.OrderFj;
import com.lans.scm.bean.OrderItem;
import com.lans.scm.bean.OrderItemFj;
import com.lans.scm.common.DeptType;
import com.lans.scm.service.DeptService;
import com.lans.scm.service.OrderFjService;
import com.lans.scm.service.OrderItemFjService;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequestMapping("/psview/fenjian")
@RestController
public class FjController {

    @Autowired
    OrderItemFjService orderItemFjService;
    @Autowired
    OrderFjService  orderFjService;
    @Autowired
    DeptService deptService;


    @PostMapping("/saveOrUpdate")
    public Result saveOrUpdate(@RequestBody OrderItemFj fjInfo){
        //1.先判断父级订单在不在，不在的话创建--在的话，直接更新
        orderItemFjService.saveOrUpdate(fjInfo);
        return  Result.success(fjInfo.getId());
    }


    @PostMapping("/saveOrUpdates")
    public Result saveOrUpdates(@RequestBody List<OrderItemFj> list){
        orderItemFjService.saveOrUpdateBatch(list);
        return  Result.success();
    }


    @PostMapping("/saveOrUpdateOrder")
    @Transactional
    public  Result saveOrUpdateOrder(@RequestParam("plainTime")String plainTime, @RequestBody List<OrderFj> list){
        //获取配送中心机构
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);


        String code = "FJ"+ DateUtils.get_hms();
        list.forEach(order ->{
            //先检查是否已经有这个分拣订单了
            OrderFj orderFj = orderFjService.getOneOpt(new LambdaQueryWrapper<OrderFj>().eq(OrderFj::getPlainTime, plainTime).eq(OrderFj::getUid, order.getUid())).orElse(null);
            if (orderFj == null){
                order.setCode(code+order.getUid());
                order.setDeptId(dept_pszx.getId());
                order.setPlainTime(plainTime);
                orderFjService.save(order);
            }else{
                order.setId(orderFj.getId());
            }
            List<Long> list_orderItemIds = order.getList_items().stream().map(OrderItem::getId).toList();
            boolean update = orderItemFjService.update(new LambdaUpdateWrapper<OrderItemFj>().in(OrderItemFj::getOrderItemId, list_orderItemIds)
                    .set(OrderItemFj::getPid, order.getId()));

        });
        return  Result.success();
    }
}
