package com.lans.scm.controller.mobile.xcx.xj;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.lans.scm.bean.Supplier;
import com.lans.scm.bean.XyItem;
import com.lans.scm.bean.XyOrder;
import com.lans.scm.service.SupplierService;
import com.lans.scm.service.XyItemDetailService;
import com.lans.scm.service.XyItemService;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;

@RestController
@RequestMapping("/xcx/xyItem")
public class XyItemController {
    @Autowired
    XyItemService xyItemService;
    @Autowired
    XyItemDetailService xyItemDetailService;
    @Autowired
    SupplierService supplierService;
//
//    @PostMapping("/setGoodsPrice")
//    @Transactional
//    public Result setGoodsPrice(@RequestParam("supplierId") int supplierId, @RequestBody XyOrder xyOrder) {
//        Date date = new Date();
//        //查找供应商
//        Supplier supplier = supplierService.getById(supplierId);
//        xyOrder.getList_items().forEach(item -> {
//            //当价格为空时，就删除
//            if (StrUtil.isEmptyIfStr(item.getTempSupplierGoodsPrice()) || item.getTempSupplierGoodsPrice() == 0) {
//                xyItemDetailService.remove(new QueryWrapper<XyItemDetail>()
//                        .eq("supplierId", supplierId)
//                        .eq("itemId", item.getId()));
//            } else { //新增或者删除
//                XyItemDetail xyItemDetail = xyItemDetailService.getOneOpt(new QueryWrapper<XyItemDetail>().eq("supplierId", supplierId).eq("itemId", item.getId())).orElse(null);
//                if (xyItemDetail == null) {
//                    xyItemDetail = new XyItemDetail();
//                    xyItemDetail.setOrderId(xyOrder.getId());
//                    xyItemDetail.setSupplierId(supplierId);
//                    xyItemDetail.setItemId(item.getId());
//                }
//                xyItemDetail.setSupplierName(supplier.getSupplierName());
//                xyItemDetail.setGoodsPrice(item.getTempSupplierGoodsPrice());
//                xyItemDetail.setGoodsId(item.getGoodsId());
//                xyItemDetail.setCgId(item.getCgId());
//                xyItemDetail.setQuoteTime(date);
//                xyItemDetailService.saveOrUpdate(xyItemDetail);
//            }
//            //获取最低的那个detail,并且设置给xyItem
//            List<XyItemDetail> list_details = xyItemDetailService.list(new QueryWrapper<XyItemDetail>()
//                    .eq("itemId", item.getId()).orderByAsc("goodsPrice"));
//            if (list_details.isEmpty()){
//                item.setGoodsPrice(null);
//                item.setSupplierId(null);
//                item.setSupplierName(null);
//            }else{
//                XyItemDetail detail_min = list_details.get(0);
//                item.setGoodsPrice(detail_min.getGoodsPrice()+"");
//                item.setSupplierId(detail_min.getSupplierId());
//                item.setSupplierName(detail_min.getSupplierName());
//            }
//            //更新item
//            xyItemService.update(new UpdateWrapper<XyItem>()
//                    .set("goodsPrice", item.getGoodsPrice())
//                    .set("supplierId", item.getSupplierId())
//                    .set("supplierName", item.getSupplierName())
//                    .eq("id", item.getId()));
//        });
//        return Result.success();
//    }
//
//
//    @GetMapping("/getDetailsByItemId")
//    public Result getDetailsByItemId(int itemId){
//        List<XyItemDetail> list_details = xyItemDetailService.list(new QueryWrapper<XyItemDetail>()
//                .eq("itemId", itemId).orderByAsc("goodsPrice"));
//        return Result.success(list_details);
//    }
//
//    @PostMapping("/bindSupplier")
//    public Result bindSupplier(@RequestBody XyItemDetail detail){
//        XyItem item = xyItemService.getById(detail.getItemId());
//        item.setSupplierId(detail.getSupplierId());
//        item.setSupplierName(detail.getSupplierName());
//        item.setGoodsPrice(detail.getGoodsPrice()+"");
//        xyItemService.updateById(item);
//        return  Result.success();
//    }
//
//
//




}
















