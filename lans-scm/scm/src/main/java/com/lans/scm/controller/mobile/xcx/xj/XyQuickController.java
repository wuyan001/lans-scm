package com.lans.scm.controller.mobile.xcx.xj;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.service.*;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/xcx/xy/quick")
public class XyQuickController {
    @Autowired
    SupplierService supplierService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    CgTemplateItemService cgTemplateItemService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
//
//
//    @GetMapping("/getQuickOrderList")
//    public Result getQuickOrderList(int cgId,  String plainTime) {
//
//
//
//
//        List<OrderItem> list_cg_items = orderItemService.list(new QueryWrapper<OrderItem>().like("plainTime", plainTime).eq("cgId", cgId));
//
//        //4.依据商品进行合并
//        List<OrderItem> list_result = new ArrayList<>();
//        Map<Integer, List<OrderItem>> map_list_items_hb = list_cg_items.stream().collect(Collectors.groupingBy(OrderItem::getGoodsId));
//        map_list_items_hb.forEach((goodsId, list_items_hb) -> {
//            //进行合并---计算总订货量
//            BigDecimal bigDecimal_sum = new BigDecimal("0");
//            for (OrderItem item_hb : list_items_hb) {
//                bigDecimal_sum = bigDecimal_sum.add(new BigDecimal(item_hb.getOrderCount()));
//            }
//             //TODO: 2024-09-24 11:42  取第一个即可----修改其订货量----会有bug--无法保证所有的item中的supplierId2都一样(因为下单时候supplierId2由于清单的更改会导致不一样)
//            OrderItem item = list_items_hb.get(0);
//            item.setOrderCount(bigDecimal_sum.toPlainString());
//            //选定总部供应商
//            if (item.getSupplierId2() > 0) {
//                Supplier supplier_zb = supplierService.getById(item.getSupplierId2());
//                item.setTemp_supplierName(supplier_zb.getSupplierName());
//            } else {
//                item.setTemp_supplierName("待指定");
//            }
//            list_result.add(item);
//        });
//
//        return Result.success(list_result);
//    }
//
//    @PostMapping("/bindSupplierPrice")
//    @Transactional
//    public Result bindSupplierPrice(int  enterpriseId ,@RequestBody List<OrderItem> list_items) {
//        list_items.forEach(item -> {
//            //item--是合并后的详单-------同一到货日期,同一商品
//            orderItemService.update(new UpdateWrapper<OrderItem>()
//                    .eq("plainTime", item.getPlainTime())
//                    .eq("goodsId", item.getGoodsId())
//                    .set("supplierId2", item.getSupplierId2())
//                    .set("cgId", item.getCgId())
//                    .set("goodsPrice2", item.getGoodsPrice2()));
//            //2.应当是要修改总部供应商的供货清单的吧???????????
//            //a.获取当前商品在供货清单中的记录
//            List<SupplierGoods> list_supplier_goods = supplierGoodsService.listZbSupplierByGoodsId(enterpriseId, item.getGoodsId());
//              supplierGoodsService.removeBatchByIds(list_supplier_goods);
//              //b.然后重新绑定供应商逻辑
//            SupplierGoods supplierGoods = new SupplierGoods();
//            supplierGoods.setGoodsid(item.getGoodsId());
//            supplierGoods.setSupplierid(item.getSupplierId2());
//            supplierGoods.setGoodsPrice(item.getGoodsPrice2());
//            supplierGoodsService.save(supplierGoods);
//        });
//        return Result.success();
//    }
}














