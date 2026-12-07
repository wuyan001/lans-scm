package com.lans.scm.controller.purchase;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.SupplierType;
import com.lans.scm.common.XyOrderType;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@RequestMapping("xyOrder")
public class XyOrderController {
    @Autowired
    XyOrderService xyOrderService;
    @Autowired
    XyItemService xyItemService;
    @Autowired
    DeptService deptService;
    @Autowired
    CgTemplateItemService cgTemplateItemService;
    @Autowired
    CgTemplateService cgTemplateService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    SupplierTypeService supplierTypeService;
    @Autowired
    GoodsService goodsService;

    @GetMapping("/list_pszx_page")
    public Result list_pszx_page(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                                 @RequestParam(name = "pageSize", defaultValue = "15") Long pageSize,
                                 String startDate,String endDate) {
        QueryWrapper<XyOrder> wrapper = new QueryWrapper<XyOrder>()
                .eq("enterpriseId", LansTools.getEnterPriseId())
                .isNull("pid")
                .eq("type", XyOrderType.XJD)
                .orderByDesc("id");
        if (startDate.equals(endDate)){
            wrapper.like("createTime",startDate);
        }else{
            String endDate2 = endDate+" 23:59:59";
            wrapper.between("createTime", startDate, endDate2);
        }
        Page<XyOrder> page = xyOrderService.page(new Page<>(currentPage, pageSize),wrapper);
//        page.getRecords().forEach(order -> {
//            List<XyOrder> list = xyOrderService.lambdaQuery().eq(XyOrder::getPid, order.getId()).list();
//            order.setList_children( list);
//        });
        return Result.success(page);
    }

    @GetMapping("/getById")
    public Result getById(int orderId) {
        XyOrder order = xyOrderService.getById(orderId);
        List<XyItem> list_items = xyItemService.list(new QueryWrapper<XyItem>().eq("orderId", orderId));
        order.setList_items(list_items);
        return Result.success(order);
    }

    @PostMapping("/saveOrUpdate_pszx")
    @Transactional
    public Result saveOrUpdate_pszx(@RequestBody XyOrder order) {
        //1.判断是否是新增
        if (order.getId() == null || order.getId() == 0) { //新增
            Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);
            order.setDeptId(dept_pszx.getId());
        }else{
            boolean remove = xyItemService.lambdaUpdate().eq(XyItem::getOrderId, order.getId()).remove();

        }
        order.setType(XyOrderType.XJD);
        xyOrderService.saveOrUpdate(order);
        //2.设置详单
        order.getList_items().forEach(item->{
            Goods goods = goodsService.getById(item.getGoodsId());
            item.setGoodsCode(goods.getCode());//设置编码
            item.setOrderId(order.getId());
             item.setQuoteStartTime(order.getQuoteStartTime());
             item.setQuoteEndTime(order.getQuoteEndTime());
             item.setPublicTime(order.getPublicTime());
            item.setType(XyOrderType.XJD);

        });
        xyItemService.saveBatch(order.getList_items());
        return Result.success();
    }

    @GetMapping("/delById")
    @Transactional(rollbackFor = Exception.class)
    public Result delById(int orderId) {
        XyOrder order_curr = xyOrderService.getById(orderId);
        if (order_curr.getPid() != null) {
            XyOrder order_p = xyOrderService.getById(order_curr.getPid());
            //需要更改他的supplierIds
            List<String> list_supplier_ids = new ArrayList<>(Arrays.stream(order_p.getSupplierIds().split(",")).toList());
            list_supplier_ids.remove(""+order_curr.getSupplierId());
            //更新id
            boolean update = xyOrderService.lambdaUpdate().set(XyOrder::getSupplierIds, String.join(",", list_supplier_ids)).eq(XyOrder::getId, order_p.getId()).update();
        }
        boolean b = xyOrderService.removeById(orderId);
        //详单自动就删除了
        return Result.success();
    }

    @GetMapping("/pushToSuppliers")
    @Transactional(rollbackFor = Exception.class)
    public Result pushToSuppliers(Long orderId,String supplierIds){

        if (!StrUtil.isEmptyIfStr(supplierIds)) {
            String[] aar_supplierIds = supplierIds.split(",");
            List<Long> list_supplierIds = Arrays.stream(aar_supplierIds).map(Long::parseLong).toList();

            //1.校验是否已经推给供应商了
            List<XyOrder> list_children_local = xyOrderService.lambdaQuery().eq(XyOrder::getPid, orderId).list();
            List<Long> list_children_local_ids = list_children_local.stream().map(XyOrder::getSupplierId).filter(Objects::nonNull).toList();

            //查询新的供应商
            List<Long> list_supplier_ids_add = list_supplierIds.stream().filter(supplierId -> !list_children_local_ids.contains(supplierId)).toList();




            XyOrder order = xyOrderService.getById(orderId);
            List<XyItem> list_items = xyItemService.lambdaQuery().eq(XyItem::getOrderId, orderId).list();

            list_items.forEach(item ->{
                item.setTempId(item.getId());//将id临时存起来
            });
//            for (Long supplierId : list_supplierIds) {
            for (Long supplierId : list_supplier_ids_add) { //只要新增就可以
                //进行拷贝就行
                Supplier supplier = supplierService.getById(supplierId);
                if (supplier != null){
                    order.setId(null);
                    order.setPid(orderId);
                    order.setSupplierId(supplierId);
                    order.setCode("BJD"+DateUtils.get_hms());
                    order.setType(XyOrderType.BJD);
                    order.setSupplierName(supplier.getSupplierName());
                    xyOrderService.save(order);
                    list_items.forEach(item->{
                        item.setId(null);
                        item.setOrderId(order.getId());
                        item.setPid(item.getTempId());//id被更改了
                        item.setSupplierId(supplierId);
                        item.setType(XyOrderType.BJD);
                        item.setSupplierName(supplier.getSupplierName());
                    });
                    xyItemService.saveBatch(list_items);
                }
            }

            //需要更新他的下推时间
            //总的supplierIds
            ArrayList<Long> list_supplier_ids_all = new ArrayList<>();
            list_supplier_ids_all.addAll(list_children_local_ids);
            list_supplier_ids_all.addAll(list_supplier_ids_add);
            String supplier_ids = list_supplier_ids_all.stream().map(id -> "" + id).collect(Collectors.joining(","));
            boolean update = xyOrderService.lambdaUpdate()
                    .set(XyOrder::getPushdownTime, DateUtils.get_hms2())
                    .set(XyOrder::getSupplierIds, supplier_ids)
                    .eq(XyOrder::getId, orderId).update();

        }
//        XyOrder order = xyOrderService.getById(orderId);
//        List<XyItem> list_items = xyItemService.lambdaQuery().eq(XyItem::getOrderId, orderId).list();
//        if (!StrUtil.isEmptyIfStr(supplierIds)){
//            String[] aar_supplierIds = supplierIds.split(",");
//            List<Long> list_supplierIds = Arrays.stream(aar_supplierIds).map(Long::parseLong).toList();
//            for (Long supplierId : list_supplierIds) {
//                //进行拷贝就行
//                Supplier supplier = supplierService.getById(supplierId);
//                if (supplier != null){
//                    order.setId(null);
//                    order.setPid(orderId);
//                    order.setSupplierId(supplierId);
//                    order.setSupplierName(supplier.getSupplierName());
//                    xyOrderService.save(order);
//                    list_items.forEach(item->{
//                        item.setId(null);
//                        item.setOrderId(order.getId());
//                        item.setPid(item.getId());
//                        item.setSupplierId(supplierId);
//                        item.setSupplierName(supplier.getSupplierName());
//                    });
//                    xyItemService.saveBatch(list_items);
//                }
//            }
//        }
   return Result.success();
    }


    @GetMapping("/listSuppliersByOrderId")
    public Result listSuppliersByOrderId(Long orderId) {
        XyOrder order = xyOrderService.getById(orderId);
        if (!StrUtil.isEmptyIfStr(order.getSupplierIds())){
            List<Supplier> list = supplierService.lambdaQuery().inSql(Supplier::getId, order.getSupplierIds()).list();
            return Result.success(list);
        }
        return Result.success();
    }



    @GetMapping("/pageSupplier")
    public Result pageSupplier(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                               @RequestParam(name = "pageSize", defaultValue = "10") Long pageSize,
                               String supplierName,  Integer supplierTypeId,Long xyOrderId) {


        List<XyItem> list_xy_item_ids = xyItemService.lambdaQuery().eq(XyItem::getOrderId, xyOrderId).list();

        List<String> list_goodsIds = list_xy_item_ids.stream().map(item -> ""+item.getGoodsId()).toList();

//        String goodsids = String.join(",", list_goodsIds);
        String inClause = "goodsid IN (" + String.join(",", list_goodsIds) + ")";
        LambdaQueryWrapper<Supplier> queryWrapper = new LambdaQueryWrapper<Supplier>()
                .eq(Supplier::getEnterpriseId, LansTools.getEnterPriseId())
                .eq(Supplier::getType, SupplierType.ZB)//需要的是总部供应商
//                .exists("select 1 from supplier_goods where supplier_goods.supplierid = supplier.id and supplier_goods.goodsid in ({0})", goodsids)
//                .apply("EXISTS (SELECT 1 FROM supplier_goods " +
//                        "WHERE supplier_goods.supplierid = supplier.id AND " + inClause + ")")
                .orderByDesc(Supplier::getId);//倒序
        if (StrUtil.isNotEmpty(supplierName)) { //名称或者简拼
            queryWrapper.like(Supplier::getSupplierName,supplierName);
        }

        if (ObjectUtil.isNotEmpty(supplierTypeId)) {
            List<Integer> list_supplierTypeIds = new ArrayList<>();
            querySupplierTypeId(supplierTypeId, list_supplierTypeIds);
            queryWrapper.in(Supplier::getSupplierTypeId, list_supplierTypeIds);
        }else{
            queryWrapper.apply("EXISTS (SELECT 1 FROM supplier_goods " +
                    "WHERE supplier_goods.supplierid = supplier.id AND " + inClause + ")");
        }
        Page<Supplier> page = supplierService.page(new Page<>(currentPage, pageSize), queryWrapper);
        page.getRecords().forEach(supplier->{

            //2.定义类别
            SupplierTypes supplierType = supplierTypeService.getById(supplier.getSupplierTypeId());
            if (supplierType != null){
                supplier.setSupplierTypeName(supplierType.getName());
            }
        });
        return Result.success(page);
    }




    private void querySupplierTypeId(Integer supplierTypeId, List<Integer> list_supplierTypeIds) {
        list_supplierTypeIds.add(supplierTypeId);
        if (supplierTypeId != 0) {
            List<Integer> list_parentIds = supplierTypeService.getIdsByParentId(supplierTypeId);
            list_parentIds.forEach(item -> {
                querySupplierTypeId(item, list_supplierTypeIds);
            });
        }
    }
}

























