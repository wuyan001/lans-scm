package com.lans.scm.controller.purchase;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.SupplierGoods;
import com.lans.scm.bean.XyItem;
import com.lans.scm.bean.XyItemDetail;
import com.lans.scm.bean.XyOrder;
import com.lans.scm.common.SupplierType;
import com.lans.scm.common.XyOrderType;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@RequestMapping("xypb")
public class XyPBController {
    @Autowired
    XyOrderService xyOrderService;
    @Autowired
    XyItemService xyItemService;
    @Autowired
    XyItemDetailService xyItemDetailService;
    @Autowired
    SupplierGoodsService supplierGoodsService;

    @GetMapping("/list")
    public Result list(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                       @RequestParam(name = "pageSize", defaultValue = "15") Long pageSize,
                       String startDate, String endDate) {
        QueryWrapper<XyOrder> wrapper = new QueryWrapper<XyOrder>()
                .eq("enterpriseId", LansTools.getEnterPriseId())
                .isNull("pid")
                .isNotNull("supplierIds")//下推供应商后才能获取
                .orderByDesc("id");
        if (startDate.equals(endDate)) {
            wrapper.like("createTime", startDate);
        } else {
            String endDate2 = endDate + " 23:59:59";
            wrapper.between("createTime", startDate, endDate2);
        }
        Page<XyOrder> page = xyOrderService.page(new Page<>(currentPage, pageSize), wrapper);
        page.getRecords().forEach(order -> {
            List<XyOrder> list = xyOrderService.lambdaQuery().eq(XyOrder::getPid, order.getId()).eq(XyOrder::getType, XyOrderType.BJD).list();
            order.setList_children(list);
        });
        return Result.success(page);
    }

    @GetMapping("/getSyncOrder")
    public Result getSyncOrder(Long orderId) {
        XyOrder order = xyOrderService.getById(orderId);
        List<XyItem> list = xyItemService.lambdaQuery().eq(XyItem::getOrderId, orderId).list();
        order.setList_items(list);
        //2.获取各个供应商的报价
        list.forEach(item -> {
            List<XyItem> list_children_items = xyItemService.lambdaQuery().eq(XyItem::getPid, item.getId()).eq(XyItem::getType, XyOrderType.BJD).list();
            item.setList_item_children(list_children_items);
            //需要查询他有多少备注
            List<XyItemDetail> list_detail = xyItemDetailService.lambdaQuery().eq(XyItemDetail::getItemId, item.getId()).list();
            item.setList_item_detail(list_detail);
        });
        return Result.success(order);
    }

    @PostMapping("/submitPs")
    public Result submitPs(@RequestBody XyItemDetail detail) {
        boolean save = xyItemDetailService.save(detail);
        return Result.success();
    }

    @PostMapping("/importFile")
    @Transactional(rollbackFor = Exception.class)
    public Result importFile(@RequestBody XyOrder xyOrder) {
        //1.获取id
        List<XyItem> list_items_local = xyItemService.lambdaQuery().eq(XyItem::getOrderId, xyOrder.getId()).list();
        List<XyItem> list_items_upload = xyOrder.getList_items();
        Map<String, List<XyItem>> map_goodsCode_list = list_items_upload.stream().collect(Collectors.groupingBy(XyItem::getGoodsCode));
        list_items_local.forEach(item_local -> {
            List<XyItem> list_xy_upload = map_goodsCode_list.get(item_local.getGoodsCode());
            if (!list_xy_upload.isEmpty()) {
                XyItem xy_item_first_upload = list_xy_upload.get(0);//理论上就只有一个
                item_local.setGoodsPrice(xy_item_first_upload.getGoodsPrice());
                item_local.setPs(xy_item_first_upload.getPs());
                boolean update = xyItemService.lambdaUpdate().set(XyItem::getGoodsPrice, xy_item_first_upload.getGoodsPrice())
                        .set(XyItem::getPs, xy_item_first_upload.getPs())
                        .eq(XyItem::getId, item_local.getId()).update();
            }
        });
        long count_quote = 0;//报价的数量
        BigDecimal quote_price_money = BigDecimal.ZERO;//报价的总金额
        BigDecimal quote_order_money = BigDecimal.ZERO;//报价的单据金额
        for (XyItem item : list_items_local) {
            if (item.getGoodsPrice() != null) {
                quote_price_money = quote_price_money.add(item.getGoodsPrice());
                count_quote++;
                if (item.getOrderCount() != null) {
                    //计算单据金额
                    quote_order_money = quote_order_money.add(item.getGoodsPrice().multiply(item.getOrderCount()));
                }
            }
        }
        //更新原始单上的报价数量---报价总金额---报价单价金额
        boolean update = xyOrderService.lambdaUpdate()
                .set(XyOrder::getQuoteTime, DateUtils.get_hms2())
                .set(XyOrder::getQuoteCount, count_quote)
                .set(XyOrder::getOrderMoney, quote_order_money)
                .set(XyOrder::getPriceMoney, quote_price_money)
                .eq(XyOrder::getId, xyOrder.getId())
                .update();
        return Result.success();
    }

    @PostMapping("/createBidOrder")
    @Transactional(rollbackFor = Exception.class)
    public Result createBidOrder(@RequestBody XyOrder order_xj) {
        List<XyItem> list_items_xj = order_xj.getList_items();

        generateBidOrder(order_xj, list_items_xj);
        return Result.success();
    }

    private void generateBidOrder(XyOrder order_xj, List<XyItem> list_items_xj) {
        long xjd_id = order_xj.getId();

        //1.原始单进行回写
        list_items_xj.forEach(item -> {
            xyItemService.lambdaUpdate()
                    .set(XyItem::getSupplierId, item.getSupplierId())
                    .set(XyItem::getGoodsPrice, item.getGoodsPrice())
                    .set(XyItem::getSupplierName, item.getSupplierName())
                    .eq(XyItem::getId, item.getId())
                    .update();
        });


        //更新询价单上数据
        String list_zb_supplierIds = list_items_xj.stream().filter(Objects::nonNull).map(item -> "" + item.getSupplierId()).distinct().collect(Collectors.joining(","));

        //2.创建中标单据
        order_xj.setPid(xjd_id);
        order_xj.setId(null);
        order_xj.setType(XyOrderType.ZBD);
        order_xj.setCode("ZBD" + DateUtils.get_hms());
        order_xj.setZbSupplierIds(list_zb_supplierIds);

        //orderMoney与priceMoney
        long count_quote = 0;//报价的数量
        BigDecimal quote_price_money = BigDecimal.ZERO;//报价的总金额
        BigDecimal quote_order_money = BigDecimal.ZERO;//报价的单据金额
        for (XyItem item : list_items_xj) {
            if (item.getGoodsPrice() != null) {
                quote_price_money = quote_price_money.add(item.getGoodsPrice());
                count_quote++;
                if (item.getOrderCount() != null) {
                    //计算单据金额
                    quote_order_money = quote_order_money.add(item.getGoodsPrice().multiply(item.getOrderCount()));
                }
            }
        }
        order_xj.setQuoteCount((int) count_quote);
        order_xj.setPriceMoney(quote_price_money);
        order_xj.setOrderMoney(quote_order_money);

        //a.判断是否是整单中标--或者只有一个供应商
        if (order_xj.isOrderBid() || !list_zb_supplierIds.contains(",")) {
            XyItem item_first = list_items_xj.get(0);
            order_xj.setSupplierId(item_first.getSupplierId());
            order_xj.setSupplierName(item_first.getSupplierName());
        }


        xyOrderService.save(order_xj);
        list_items_xj.forEach(item -> {
            item.setPid(item.getId());
            item.setId(null);
            item.setType(XyOrderType.ZBD);
            item.setOrderId(order_xj.getId());
        });
        xyItemService.saveBatch(list_items_xj);

        //3.更新原始单
        xyOrderService.lambdaUpdate()
                .set(XyOrder::getZbSupplierIds, list_zb_supplierIds)
                .set(XyOrder::getZbOrderId, xjd_id)
                .set(XyOrder::getSupplierId, order_xj.getSupplierId())
                .set(XyOrder::getSupplierName, order_xj.getSupplierName())
                .set(XyOrder::getZbTime, DateUtils.get_hms2())
                .eq(XyOrder::getId, xjd_id)
                .update();


        //4.更新更换清单
        list_items_xj.forEach(item -> {
            //a.总部供应商才可以
//            List<SupplierGoods> list_supplier_goods = supplierGoodsService.listSuppliersByGoodsIdAndSupplierType(item.getGoodsId(), SupplierType.ZB);
//            //b.将旧的删除
//            supplierGoodsService.removeBatchByIds(list_supplier_goods);
//            //c.直接新增即可---总部的供应商
//            SupplierGoods supplierGoods = new SupplierGoods();
//            supplierGoods.setGoodsid(item.getGoodsId());
//            supplierGoods.setSupplierid(Math.toIntExact(item.getSupplierId()));
//            supplierGoods.setDefault(true);
//            supplierGoods.setGoodsPrice(item.getGoodsPrice().toPlainString());
//            supplierGoodsService.save(supplierGoods);
            boolean b = supplierGoodsService.updateZbSupplierGoods(item.getGoodsId(), item.getSupplierId(), item.getGoodsPrice().toPlainString());

        });
    }


    @GetMapping("/createBidOrderByBjd")
    public Result createBidOrderByBjd(Long bjd_id){
        List<XyItem> list_items_bj = xyItemService.lambdaQuery().eq(XyItem::getOrderId,bjd_id).list();
        //2.将报价单转成询价单
        list_items_bj.forEach(item ->{
            item.setId(item.getPid());
            item.setPid(null);
        });

        //查找原始询价单
        XyOrder order_bj = xyOrderService.getById(bjd_id);
        XyOrder order_xj = xyOrderService.getById(order_bj.getPid());

        generateBidOrder(order_xj, list_items_bj);

        return Result.success();
    }
}



















