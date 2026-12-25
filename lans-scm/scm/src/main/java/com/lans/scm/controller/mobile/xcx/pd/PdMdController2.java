package com.lans.scm.controller.mobile.xcx.pd;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.common.RoleTags;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("xcx/pd2")
public class PdMdController2 {
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    UserService userService;
    @Autowired
    DeptService deptService;
    @Autowired
    PdService pdService;
    @Autowired
    PdItemService pdItemService;
    @Autowired
    RoleService roleService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    InventoryFlowService inventoryFlowService;

    @GetMapping("/listMdGoods")
    public Result listMdGoods(int mdId, int inventoryId) {
        List<Supplier> list = new ArrayList<>();
        List<InventoryItems> list_md_goods = new ArrayList<>();
        if (mdId > 0) { //门店盘点
            list_md_goods = inventoryItemsService.list(new LambdaQueryWrapper<InventoryItems>()
                    .eq(InventoryItems::getDeptId, mdId)
                    .eq(InventoryItems::isDaycare,false));//去掉日配的--日配的不需要盘点
        } else if (inventoryId > 0) {//配送中心中仓库盘点----或者是加工中心
            list_md_goods = inventoryItemsService.list(new LambdaQueryWrapper<InventoryItems>().eq(InventoryItems::getInventoryId, inventoryId));
        }

        //以物品类别来区分

        //以供应商类别来区分
        //以供应商来区分
        Map<Integer, List<InventoryItems>> map_supplierId_list = list_md_goods.stream().collect(Collectors.groupingBy(InventoryItems::getSupplierId));
        map_supplierId_list.forEach((supplierId, list_md_invenitems) -> {
            //TODO: 2024-09-29 18:11 supplierId可能为null，查询到的supplier也可能为null
            Supplier supplier = null;
            if (supplierId == 0){ //仓库中的货品可能还没有绑定供应商
                supplier = new Supplier();
                supplier.setSupplierName("未知供应商");
            }else{
                 supplier = supplierService.getById(supplierId);
            }
            //当供应商,商品--删除时候----门店商品该怎么用呢
            //供应商,商品----------都可能为空
            List<InventoryItems> list_invenitems = new ArrayList<>();
            supplier.setList_invenItems(list_invenitems);
            for (InventoryItems inventoryItem : list_md_invenitems) {
                Goods goods = goodsService.getById(inventoryItem.getGoodsId());
                if (goods == null){
                    continue;
                }
                //获取商品的单位
//                Unit unit = goodsUnitService.findUnitByType(inventoryItem.getGoodsId(), GoodsUnitType.ORDER.getType());
                Unit unit = goodsUnitService.findUnitByType(inventoryItem.getGoodsId(), GoodsUnitType.BASE.getType());
                inventoryItem.setGoodsName(goods.getName());
                inventoryItem.setSupplierName(supplier.getSupplierName());
                inventoryItem.setGoodsSpec(goods.getSpec());
                inventoryItem.setGoodsUnit(unit.getName());
                list_invenitems.add(inventoryItem);
            };
            list.add(supplier);
        });
        return Result.success(list);
    }

    @GetMapping("/listMdAccounts")
    public Result listMdAccounts(int mdId, int inventoryId) {
        List<User> list_user = new ArrayList<>();
        if (mdId > 0) { //获取门店的账号
            List<Dept> list_md_depts = deptService.queryAllSubDepts(mdId);
            //此处肯定不为null--可直接使用join
            String list_dept_ids = list_md_depts.stream().map(dept -> dept.getId() + "").collect(Collectors.joining(","));
            //2.查询对应的用户
            list_user = userService.list(new QueryWrapper<User>().inSql("dept_id", list_dept_ids));
        } else if (inventoryId > 0) {//获取仓库的账号---配送中心仓库---也有可能是加工中心仓库
            Inventory inventory_pszx = inventoryService.getById(inventoryId); //这个仓库是配送中心的---或者加工中心
            //只要是配送中心或者加工中心机构下的账号都过滤出来---只获取库管,采购员
            list_user = userService.list(new QueryWrapper<User>().eq("dept_id", inventory_pszx.getDeptId()));
        }
        return Result.success(list_user);
    }


    @PostMapping("/submitPds")
    @Transactional
    public Result submitPds(int uid, @RequestBody List<InventoryItems> list_items) {
        String tag_pdUnames = list_items.stream().map(InventoryItems::getPdUname).distinct().collect(Collectors.joining(","));
        User user = userService.getById(uid);
        //1.创建盘点单
        Inventory inventory = inventoryService.getById(list_items.get(0).getInventoryId());
        Pd order_pd = new Pd();
        order_pd.setCreateTime(new Date());
        order_pd.setCreateBy(user.getNickname());
        order_pd.setCount(list_items.size());
        order_pd.setInventoryId(inventory.getId());
        order_pd.setInventoryName(inventory.getInventoryName());
        order_pd.setCode("PD" + DateUtils.get_hms());
        order_pd.setTag(tag_pdUnames);
        pdService.save(order_pd);
        list_items.forEach(item -> {
            PdItem pdItem = new PdItem();
            pdItem.setInvenItemId(item.getId());
            pdItem.setInventoryName(inventory.getInventoryName());
            pdItem.setCountPre(item.getCount());
            pdItem.setPid(order_pd.getId());
//            pdItem.setLastPrice(item.getLastPrice());
            pdItem.setInventoryId(item.getInventoryId());
            pdItem.setGoodsId(item.getGoodsId());
            pdItem.setGoodsName(item.getGoodsName());
            pdItem.setGoodsSpec(item.getGoodsSpec());
            pdItem.setGoodsUnit(item.getGoodsUnit());
            pdItem.setPdUid(item.getPdUid());
            pdItem.setPdUname(item.getPdUname());
            pdItem.setTag(item.getSupplierName());
            pdItemService.save(pdItem);
        });
        return Result.success();
    }

    @GetMapping("/list")
    public Result list(int uid, int mdId) {
        //1.获取门店的仓库
        int inventoryId = -1;
        ArrayList<Pd> list_result = new ArrayList<>();
        List<Inventory> list_inveoties = inventoryService.list(new QueryWrapper<Inventory>().eq("deptId", mdId)); //门店的话,只能有一个仓库--要是多个仓库,怎么办????
        if (list_inveoties.isEmpty()){
            return Result.success(list_result);
        }else{
            inventoryId =    list_inveoties.get(0).getId();
        }
        //默认取最近的10条盘点单(10条是大盘点单)
        List<Pd> list_pds = pdService.list(new LambdaQueryWrapper<Pd>().eq(Pd::getInventoryId, inventoryId).orderByDesc(Pd::getId).last("limit 10"));

        if (roleService.isRoleByUid(uid, RoleTags.CSZ)) { //厨师长---依据每个人进行区分
            list_pds.forEach(pd -> {
                List<PdItem> list_items = pdItemService.list(new QueryWrapper<PdItem>().eq("pid", pd.getId()));
                Map<Integer, List<PdItem>> map_pdUid_list_items = list_items.stream().collect(Collectors.groupingBy(PdItem::getPdUid));
                map_pdUid_list_items.forEach((pdUid, list_pd_items) -> {
                    //虚拟构建盘点单
                    Pd pd_result = new Pd();
                    BeanUtils.copyProperties(pd,pd_result);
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
                });
            });


        } else {//不是厨师长,只获取自己的盘点项目
            for (Pd pd : list_pds) {
                List<PdItem> list_self_items = pdItemService.list(new QueryWrapper<PdItem>().eq("pid", pd.getId()).eq("pdUid", uid));
                if (list_self_items.isEmpty()){
                    continue;
                }
                //虚拟构建盘点单
                Pd pd_result = new Pd();
                BeanUtils.copyProperties(pd,pd_result);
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
        return Result.success(list_result);
    }
    @GetMapping("/findById")
    public Result findById(int pdId,int pdUid) {
        Pd pd = pdService.getById(pdId);
        List<PdItem> list_items = pdItemService.list(new QueryWrapper<PdItem>().eq("pid", pdId).eq("pdUid", pdUid));
        pd.setCount(list_items.size());
        pd.setPdUname(list_items.get(0).getPdUname());
        pd.setList_items(list_items);
        //获取虚拟单的tag
        pd.setTag(pd.getInventoryName()+"/"+list_items.stream().map(PdItem::getTag).distinct().collect(Collectors.joining(",")));
        //计算已盘点的数量
        long count_pd = list_items.stream().filter(item -> !StrUtil.isEmptyIfStr(item.getCountPd())).count();
        pd.setCountPd((int) count_pd);
        pd.setList_items(list_items);
        return Result.success(pd);
    }

    /**
     * 提交盘点数据
     */
    @PostMapping("/submitPdItem")
    @Transactional
    public Result submitPdItem(@RequestBody PdItem pdItem, int uid) {
        User user = userService.getById(uid);
        //先更新盘点单的盘点数量
        PdItem pdItem_old = pdItemService.getById(pdItem.getId());
        if (StrUtil.isEmptyIfStr(pdItem_old.getUpdateTime())) {
            Pd pd = pdService.getById(pdItem.getPid());
            pd.setCountPd(pd.getCountPd() + 1);
            pdService.updateById(pd);
            pdItem.setFirstSubmit( true);
        }
        // 1.更新盘点详单
        boolean b = pdItemService.updateById(pdItem);
        //2.更新仓库与流水
        inventoryItemsService.updateCountByMdPd(pdItem.getInvenItemId(),pdItem);
        return Result.success();
    }
}




















