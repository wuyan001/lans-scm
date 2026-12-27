package com.lans.scm.controller.mobile.xcx.pick;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.*;
import com.lans.scm.service.*;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("xcx/pick")
public class PickXcxController {
    @Autowired
    RoleService roleService;
    @Autowired
    OrderService orderService;
    @Autowired
    OrdersPickService ordersPickService;
    @Autowired
    OrderItemPickService orderItemPickService;
    @Autowired
    UserService userService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    GoodstypeService goodstypeService;
    @Autowired
    GoodsService goodsService;

    @GetMapping("/getOrders")
    public Result getOrders(int uid) {

        List<OrdersPick> list = new ArrayList<>();

        //判断是档口还是厨师长
        if (roleService.isRoleByUid(uid, RoleTags.DKDHY)) {
            //档口
            list = ordersPickService.list(new QueryWrapper<OrdersPick>()
                    .eq("uid", uid)
                    .orderByDesc("id")
                    .last("limit 8"));
        } else if (roleService.isRoleByUid(uid, RoleTags.CSZ)) {
            //获取当前用户的门店
            User user = userService.getById(uid);
            //1.获取当前门店下的单据
            list = ordersPickService.list(new QueryWrapper<OrdersPick>()
                    .eq("mdId", user.getDeptId())
                    .orderByDesc("id").last("limit 8"));
        }
        return Result.success(list);
    }

    /**
     * 领料单详情
     */
    @GetMapping("/getById")
    public Result getById(Long orderId) {
        if (orderId == null) {
            return Result.error("领料单id不能为空");
        }
        OrdersPick order = ordersPickService.getById(orderId);
        if (order == null) {
            return Result.error("领料单不存在");
        }
        List<OrderItemPick> list_items = orderItemPickService.list(new QueryWrapper<OrderItemPick>().eq("orderId", orderId));
        order.setList_items(list_items);
        return Result.success(order);
    }


    @RequestMapping("/listCates_twolayer")
    public Result listCates_twolayer(int mdId) {

        List<Goodstype> list = new ArrayList<>();


        Goodstype type_all_1 = new Goodstype();
        List<Goodstype> list_sub1 = new ArrayList<>();
        type_all_1.setList_sub(list_sub1);
        type_all_1.setName("全部");

        Goodstype type_all_2 = new Goodstype();
        type_all_2.setName("全部");

        list_sub1.add(type_all_2);

        list.add(0, type_all_1);


        //1.从仓库中获取所有商品---最终目的是构建类别
        List<InventoryItems> list_inventory_items = inventoryItemsService.list(new QueryWrapper<InventoryItems>().eq("deptId", mdId));
        List<Long> list_inventory_goodsIds = list_inventory_items.stream().map(InventoryItems::getGoodsId).toList();
        //2.获取类别---仓库中没有商品
        if (list_inventory_goodsIds.isEmpty()) {
            //TODO: 2024-10-17 18:50 --这里是多增加的一个全部----为数据美观，可以留下
            list.add(type_all_1);
            return Result.success(list);
        }
        List<Goods> list_inventory_goods = goodsService.list(new QueryWrapper<Goods>().in("id", list_inventory_goodsIds));

        /**
         *
         * [1,2],[1,2]
         * [3,4],[3,5]
         * [2]
         */

        List<String[]> list_goodsTypeIds = new ArrayList<>();
        list_inventory_goods.forEach(goods -> {
            if (StrUtil.isEmptyIfStr(goods.getGoodsTypePath())){
                goods.setGoodsTypePath(goods.getGoodsTypeId()+"");
            }
            String[] goodsType_path_ids = goods.getGoodsTypePath().split(",");
            if (goodsType_path_ids.length > 2) {
                String[] goodsType_path_ids_result = Arrays.copyOfRange(goodsType_path_ids, 0, 2);
                list_goodsTypeIds.add(goodsType_path_ids_result);
            } else {
                list_goodsTypeIds.add(goodsType_path_ids);
            }
        });

        /**
         * map_result
         * 1---[2]
         * 2---[]
         * 3---[4,5]
         */
        HashMap<Integer, Set<Integer>> map_result = new HashMap<>();
        list_goodsTypeIds.forEach(goodsTypePathArray -> {
            int key = Integer.parseInt(goodsTypePathArray[0]);
            int value = 0;
            if (goodsTypePathArray.length == 1) {

            } else {
                value = Integer.parseInt(goodsTypePathArray[1]);
            }

            if (map_result.containsKey(key)) {
                if (value > 0) {
                    map_result.get(key).add(value);
                }
            } else {
                HashSet<Integer> set = new HashSet<>();
                if (value > 0) {
                    set.add(value);
                }
                map_result.put(key, set);
            }
        });
        //遍历map--使用keyset
        for (Integer key : map_result.keySet()) {
            //一级
            Goodstype goodstype = goodstypeService.getById(key);
            list.add(goodstype);


            Goodstype type_all_2_single = new Goodstype();
            type_all_2_single.setName("全部");

            //二级
            Set<Integer> set_values = map_result.get(key);
            List<Goodstype> list_sub = new ArrayList<>();
            if (!set_values.isEmpty()) {
                list_sub = goodstypeService.list(new QueryWrapper<Goodstype>().in("id", set_values));
            }
            goodstype.setList_sub(list_sub);

            //顶部的全部
            list_sub1.addAll(list_sub);

            list_sub.add(0, type_all_2_single);
        }
        return Result.success(list);
    }


    /**
     * 分页加载
     * 默认30条
     */
    @RequestMapping("/listGoodsByCate")
    public Result listGoodsByCate(
            @RequestParam("uid") int uid,
            @RequestParam(required = false, defaultValue = "1") int currPage,
            @RequestParam(required = false, defaultValue = "14") int pageSize,
            @RequestParam(required = false) Integer cate1_id,
            @RequestParam(required = false) Integer cate2_id) {

        User user = userService.getById(uid);
        List<InventoryItems> list_inventory_items = inventoryItemsService.list(new QueryWrapper<InventoryItems>()
                .eq("deptId", user.getMdId())
                .eq("daycare", false) //领料单---获取时,过滤掉日配的
        );
        List<Long> list_goodsIds = list_inventory_items.stream().map(InventoryItems::getGoodsId).toList();

        if (list_goodsIds.isEmpty()){
             return  Result.success(new ArrayList<Goods>());
        }
        QueryWrapper<Goods> wrapper = new QueryWrapper<Goods>().in("id", list_goodsIds);
        //cate1_id--不可能是null
        if (cate1_id == null && cate2_id == null) { //查询所有商品

        } else if (cate1_id == null ) { //查询二级目录下所有商品
            wrapper.like("goodsTypePath", cate2_id);
        } else if (cate2_id == null){ //查询一级下的二级下的商品
            wrapper.like("goodsTypePath", cate1_id);
        }else {
            wrapper.like("goodsTypePath", cate1_id + ","+cate2_id);
        }

//        List<Integer> list_goodsTypeIds = new ArrayList<>();
//        if (cate1_id == null && cate2_id == null) { //查询所有商品
//
//        } else if (cate1_id != null && cate2_id == null) { //查询二级目录下所有商品
//            queryGoodsTypeId(cate1_id, list_goodsTypeIds);
//            wrapper.inSql("goodsTypeId", list_goodsTypeIds.stream().map(String::valueOf).collect(Collectors.joining(",")));
//        } else { //查询一级下的二级下的商品
//            queryGoodsTypeId(cate2_id, list_goodsTypeIds);
//            wrapper.inSql("goodsTypeId", list_goodsTypeIds.stream().map(String::valueOf).collect(Collectors.joining(",")));
//        }



        //查询第几页数据---每页默认30条数据
        wrapper.last("limit " + (currPage - 1) * pageSize + "," + pageSize);
        List<Goods> list_goods = goodsService.list(wrapper);
//        goodsService.addCartAttr_md(list_goods, uid);
        if (roleService.isRoleByUid(uid, RoleTags.CSZ)|| roleService.isRoleByUid(uid,RoleTags.DKDHY)){
            goodsService.addCartAttr_md(list_goods, uid);
        }else if (roleService.isRoleByUid(uid,RoleTags.PSZX)){
            goodsService.addCartAttr_pszx(list_goods, uid);
        }

        return Result.success(list_goods);

    }

    @PostMapping("/saveOrUpdate")
    @Transactional
    public Result saveOrUpdate(@RequestBody OrdersPick order) {
        List<OrderItemPick> list_items = order.getList_items() == null ? new ArrayList<>() : order.getList_items();
        order.setCount(list_items.size() + "");
        ordersPickService.saveOrUpdate(order);
        for (OrderItemPick item : list_items) {
            item.setOrderId(order.getId());
            item.setMdId(order.getMdId() == null ? null : order.getMdId().intValue());
            item.setEnterpriseId(order.getEnterpriseId());
            item.setUpdateTime(new Date());
        }
        orderItemPickService.saveOrUpdateBatch(list_items);
        return Result.success();
    }

    /**
     * 修改领料详单的申请数量：申请量为0则删除该详单并同步单头条目数
     */
    @PostMapping("/updateOrderItem")
    @Transactional
    public Result updateOrderItem(@RequestBody OrderItemPick item) {
        if (item.getId() == null) {
            return Result.error("领料详单id不能为空");
        }
        OrderItemPick item_local = orderItemPickService.getById(item.getId());
        if (item_local == null) {
            return Result.error("领料详单不存在");
        }
        OrdersPick order = ordersPickService.getById(item_local.getOrderId());
        if (order != null && order.getOrderChukuId() != null) {
            return Result.error("该领料单已经出库，无法修改");
        }
        if (StrUtil.isEmptyIfStr(item.getOrderCount())) {
            return Result.error("申请数量不能为空");
        }
        BigDecimal orderCount;
        try {
            orderCount = new BigDecimal(item.getOrderCount().trim());
        } catch (NumberFormatException e) {
            return Result.error("申请数量格式不正确");
        }
        if (orderCount.compareTo(BigDecimal.ZERO) <= 0) {
            orderItemPickService.removeById(item.getId());
        } else {
            orderItemPickService.lambdaUpdate()
                    .eq(OrderItemPick::getId, item.getId())
                    .set(OrderItemPick::getOrderCount, item.getOrderCount().trim())
                    .set(OrderItemPick::getUpdateTime, new Date())
                    .update();
        }
        if (order != null) {
            long count = orderItemPickService.count(new QueryWrapper<OrderItemPick>().eq("orderId", order.getId()));
            ordersPickService.lambdaUpdate()
                    .eq(OrdersPick::getId, order.getId())
                    .set(OrdersPick::getCount, count + "")
                    .update();
        }
        return Result.success();
    }

    //查询子类
    public void queryGoodsTypeId(Integer goodsTypeId, List<Integer> list_goodsTypeIds) {
        list_goodsTypeIds.add(goodsTypeId);
        if (goodsTypeId != 0) {
            List<Integer> list_parentIds = goodstypeService.getIdsByParentId(goodsTypeId);
            list_parentIds.forEach(item -> {
                queryGoodsTypeId(item, list_goodsTypeIds);
            });
        }
    }
}





















