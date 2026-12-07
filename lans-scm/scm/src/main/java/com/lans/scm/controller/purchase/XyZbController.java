package com.lans.scm.controller.purchase;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.SupplierGoods;
import com.lans.scm.bean.XyItem;
import com.lans.scm.bean.XyItemDetail;
import com.lans.scm.bean.XyOrder;
import com.lans.scm.common.SupplierType;
import com.lans.scm.common.XyOrderType;
import com.lans.scm.service.SupplierGoodsService;
import com.lans.scm.service.XyItemDetailService;
import com.lans.scm.service.XyItemService;
import com.lans.scm.service.XyOrderService;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("xyzb")
public class XyZbController {
    @Autowired
    XyOrderService xyOrderService;
    @Autowired
    XyItemService xyItemService;
    @Autowired
    XyItemDetailService xyItemDetailService;

    @GetMapping("/list")
    public Result list(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                                 @RequestParam(name = "pageSize", defaultValue = "15") Long pageSize,
                                 String startDate, String endDate) {


        LambdaQueryWrapper<XyOrder> wrapper = new LambdaQueryWrapper<XyOrder>().eq(XyOrder::getEnterpriseId, LansTools.getEnterPriseId())
                .eq(XyOrder::getType, XyOrderType.ZBD)
                .orderByDesc(XyOrder::getId);
        if (startDate.equals(endDate)){
           wrapper.like(XyOrder::getCreateTime,startDate);
        }else{
            String endDate2 = endDate+" 23:59:59";
            wrapper.between(XyOrder::getCreateTime, startDate, endDate2);
        }

        Page<XyOrder> page = xyOrderService.page(new Page<>(currentPage, pageSize),wrapper);
        return Result.success(page);
    }


    @GetMapping("/getSyncOrder")
    public  Result getSyncOrder(Long orderId){
        XyOrder order = xyOrderService.getById(orderId);
        List<XyItem> list = xyItemService.lambdaQuery().eq(XyItem::getOrderId, orderId).list();
        order.setList_items( list);
        //2.获取各个供应商的报价
        list.forEach(item->{
            List<XyItem> list_children_items = xyItemService.lambdaQuery().eq(XyItem::getPid, item.getPid()).eq(XyItem::getType, XyOrderType.BJD).list();
            item.setList_item_children(list_children_items);
            //需要查询他有多少备注
            List<XyItemDetail> list_detail = xyItemDetailService.lambdaQuery().eq(XyItemDetail::getItemId, item.getPid()).list();
            item.setList_item_detail(list_detail);
        });
        return Result.success(order);
    }
}



















