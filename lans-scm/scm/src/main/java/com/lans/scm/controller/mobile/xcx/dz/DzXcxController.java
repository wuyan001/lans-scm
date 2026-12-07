package com.lans.scm.controller.mobile.xcx.dz;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.*;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


@RestController
@RequestMapping("xcx/dz/")
public class DzXcxController {
    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    DeptService deptService;
    @Autowired
    OrderItemDzsService orderItemDzsService;
    @Autowired
    RoleService roleService;
    @Autowired
    UserService userService;
    @Autowired
    SupplierService supplierService;

    /**
     * 获取原始对账单据---供应商,门店--都会进入到这里---配送中心也hi进入来
     */
    @RequestMapping("/listDzOrgORders")
    public Result listDzOrgORders(int uid) {
        int roleType = roleService.getRoleTypeByUid(uid);
        User user = userService.getById(uid);

        //获取配送中心
        Supplier supplier_pszx = supplierService.getPszx(user.getEnterpriseId());


        //入完库的才能对账
        QueryWrapper<Order> wrapper_order = new QueryWrapper<Order>()
                .eq("type", OrderType.CGYS)
                .eq("inbound",true)
                .eq("state", OrderState.WEIGHTBACKDJ);

        if (roleType == RoleType.MD) { //厨师长--使用门店
            wrapper_order.eq("mdId", user.getDeptId());
        } else if (roleType == RoleType.GYS) {//供应商
            wrapper_order.eq("supplierId", user.getSupplierId());
        } else if (roleType == RoleType.PSZX) {//配送中心
            wrapper_order.and(qw -> qw.eq("supplierId", user.getSupplierId()).or().eq("uid", uid));
        } else if (roleType == RoleType.CG) {//采购

        }
        List<Order> list = orderService.list(wrapper_order);

        //计算金额与状态
        list.forEach(order -> {
            List<OrderItem> list_items = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", order.getId()));
            String totalMoney = orderItemService.calActualTotalMoney(list_items);
            order.setSum(totalMoney);
            String djTitle = "";
            long count_hd = 0;
            long count_cy = 0;
            long dz_cy_all = 0;
            //获取门店的单据
            List<OrderItemDzs> list_md_items = orderItemDzsService.list(new QueryWrapper<OrderItemDzs>()
                    .eq("ysOrderId", order.getId())
                    .eq("roleType", RoleType.MD));
            //获取供应商的
            List<OrderItemDzs> list_gys_items = orderItemDzsService.list(new QueryWrapper<OrderItemDzs>()
                    .eq("ysOrderId", order.getId())
                    .eq("roleType", RoleType.GYS));
            //配送中心会和门店+供应商--都会对账
            List<OrderItemDzs> list_pszx_items = orderItemDzsService.list(new QueryWrapper<OrderItemDzs>()
                    .eq("ysOrderId", order.getId())
                    .eq("roleType", RoleType.PSZX));



            if (roleService.isRoleByUid(uid, RoleTags.CSZ)) { //厨师长--门店与配送中心或者本地供应商
                count_hd = list_md_items.stream().map(OrderItemDzs::getYsItemId).distinct().count();
                count_cy = getCountCy(list_md_items);

                //门店与本地供应商或者与配送中心
                djTitle = order.getSupplierName();
                list_md_items.addAll(list_gys_items);
                list_md_items.addAll(list_pszx_items);

                dz_cy_all = getCountCy(list_md_items);

            } else if (roleService.isRoleByUid(uid, RoleTags.GYS)) {//供应商---供应商与门店与配送中心
                count_hd = list_gys_items.stream().map(OrderItemDzs::getYsItemId).distinct().count();
                count_cy = getCountCy(list_gys_items);

                if (order.getSupplierId() == supplier_pszx.getId()) {//供应商与配送中心
                    djTitle = supplier_pszx.getSupplierName();
                    //差异总量---供应商确认有差异,采购也确认有差异
                    list_gys_items.addAll(list_pszx_items);
                } else { //供应商与门店
                    Dept dept = deptService.getById(order.getMdId());
                    djTitle = dept.getDeptName();
                    //差异总量---供应商确认有差异,采购也确认有差异
                    list_gys_items.addAll(list_md_items);

                }
                dz_cy_all = getCountCy(list_gys_items);
            } else if (roleService.isRoleByUid(uid, RoleTags.PSZX)) {//配送中心---配送中心与门店与供应商
                count_hd = list_pszx_items.stream().map(OrderItemDzs::getYsItemId).distinct().count();
                count_cy = getCountCy(list_pszx_items);
                if (order.getSupplierId() == supplier_pszx.getId()) {//配送中心与门店
                    Dept dept = deptService.getById(order.getMdId());
                    djTitle = dept.getDeptName();
                    //差异总量---供应商确认有差异,采购也确认有差异
                    list_pszx_items.addAll(list_md_items);
                } else { //配送中心与供应商
                    djTitle = order.getSupplierName();
                    //差异总量---供应商确认有差异,采购也确认有差异
                    list_pszx_items.addAll(list_gys_items);
                }
                dz_cy_all = getCountCy(list_pszx_items);
            }
            order.setDjTitle(djTitle);
            order.setCount_dz_hd(count_hd);
            order.setCount_dz_cy(count_cy);
            order.setCount_dz_cy_all(dz_cy_all);
        });
        return Result.success(list);
    }


    /**
     * 供应商,门店,都会进入到这里
     */
    @GetMapping("/findById")
    public Result findById(@RequestParam("orderId") long orderId, @RequestParam("uid") int uid) {
        int roleType = roleService.getRoleTypeByUid(uid);
        Order order = orderService.getById(orderId);

        List<OrderItem> list_orderitems = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", orderId));
        BigDecimal order_sum = new BigDecimal("0");
        for (OrderItem item : list_orderitems) {

            int dzState = 0;
            //1.查看原始单--是否已经完结了呢
            if (!StrUtil.isEmptyIfStr(item.getDzPrice())) { //原始单有对账价格了--那么已经完成对账了
                dzState = DzState.AGREEN_ALL;
                //计算单据价格
                BigDecimal item_sum = new BigDecimal(item.getActualCount()).multiply(new BigDecimal(item.getDzPrice())).setScale(1, RoundingMode.DOWN);
                item.setSum(item_sum.toPlainString());
                order_sum = order_sum.add(item_sum);
            } else {
                //计算单据价格
                BigDecimal item_sum = new BigDecimal(item.getActualCount()).multiply(new BigDecimal(item.getActualPrice())).setScale(1, RoundingMode.DOWN);
                item.setSum(item_sum.toPlainString());
                order_sum = order_sum.add(item_sum);


                //对账价格----找自己提出的最新的对账价格---没有的话,就使用实收价格
                OrderItemDzs last_dz_item = orderItemDzsService.getLastDzItem(item.getId(), roleType);
                if (last_dz_item == null) { //没有核对过---使用实收价格

                } else { //核对过--使用对账价格
                    item.setDzPrice(last_dz_item.getDzPrice());
                    item.setDzPs(last_dz_item.getDzPs()); //对账备注
                }
                //对账状态
                dzState = orderItemDzsService.getDzState(roleType, item.getId());
            }
            item.setDzState(dzState);
        }
        if (roleType == RoleType.MD) {
            order.setDjTitle(order.getMdId() > 0 ? order.getSupplierName() :"配送中心");
        } else if (roleType == RoleType.GYS) {
            if (order.getMdId() > 0){
                Dept dept = deptService.getById(order.getMdId());
                order.setDjTitle(dept.getDeptName());
            }else{
                order.setDjTitle("配送中心");
            }

        }else if (roleType == RoleType.PSZX) {
            if (order.getMdId() > 0){
                Dept dept = deptService.getById(order.getMdId());
                order.setDjTitle(dept.getDeptName());
            }else{
                order.setDjTitle(order.getSupplierName());
            }

        } else if (roleType == RoleType.CG) {

        }
        order.setList_items(list_orderitems);
        order.setSum(order_sum.setScale(1, RoundingMode.DOWN).toPlainString());
        return Result.success(order);
    }

    @PostMapping("/updateDzOrderItemInfo")
    public Result updateDzOrderItemInfo(@RequestParam("uid") int uid, @RequestBody OrderItem orderItem) {
        int roleType = roleService.getRoleTypeByUid(uid);
        orderItemDzsService.generateByOrderItem(orderItem, uid);
        //如果对方报的价格和这里报的价格一样---那么应当给item设置对账价格

        OrderItemDzs lastDzItem_other = orderItemDzsService.getOtherLastDzItem(orderItem.getId(), roleType);
        if (lastDzItem_other != null && !StrUtil.isEmptyIfStr(lastDzItem_other.getDzPrice()) && Float.parseFloat(lastDzItem_other.getDzPrice()) == Float.parseFloat(orderItem.getDzPrice())) {
            //关单--都同意了---
            dzFinishUpate(orderItem);
        }


        return Result.success();
    }

    @PostMapping("/updateDzYhSum")
    public Result updateDzYhSum(@RequestBody Order order) {
        //更新优惠金额
//        orderService.update(new UpdateWrapper<Order>().set("yhSum", order.getYhSum()).eq("id", order.getId()));
        return Result.success();
    }

    @PostMapping("/updateDzOrderItems")
    @Transactional
    public Result updateDzOrderItems(@RequestParam("uid") int uid, @RequestBody List<OrderItem> list) {
        int roleType = roleService.getRoleTypeByUid(uid);
        //1.只能修改默认的---才可以---只能是原价
        for (OrderItem item : list) {
            //原始单据--修改为同意
            item.setOrderItemDzType(OrderItemDzType.INIT);
            item.setDzPrice(item.getActualPrice()); //使用实收价格
            orderItemDzsService.generateByOrderItem(item, uid);
            //1.如果两者都是同意,那么就对账结束
            //判断对方是否是这个报价---是的话就同意

            OrderItemDzs lastDzItem_other = orderItemDzsService.getOtherLastDzItem(item.getId(), roleType);
            if (lastDzItem_other != null && !StrUtil.isEmptyIfStr(lastDzItem_other.getDzPrice()) && Float.parseFloat(lastDzItem_other.getDzPrice()) == Float.parseFloat(item.getDzPrice())) {
                //关单--都同意了---
                dzFinishUpate(item);
            }
//                if (roleType == RoleType.MD) { //门店与配送中心或者供应商进行对账
//                //查找供应商是否也是同意
//                OrderItemDzs lastDzItem_gys = orderItemDzsService.getOtherLastDzItem(item.getId(), roleType);
//                if (lastDzItem_gys != null && !StrUtil.isEmptyIfStr(lastDzItem_gys.getDzPrice()) && Float.parseFloat(lastDzItem_gys.getDzPrice()) == Float.parseFloat(item.getActualPrice())) {
//                    //关单--都同意了---
//                    dzFinishUpate(item);
//                }
//            } else if (roleType == RoleType.GYS) { //供应商与门店或者配送中心对账
//                //查找门店是否同意
//                OrderItemDzs lastDzItem_md = orderItemDzsService.getOtherLastDzItem(item.getId(), roleType);
//                if (lastDzItem_md != null && !StrUtil.isEmptyIfStr(lastDzItem_md.getDzPrice()) && Float.parseFloat(lastDzItem_md.getDzPrice()) == Float.parseFloat(item.getActualPrice())) {
//                    //关单--都同意了
//                    dzFinishUpate(item);
//                }
//            }

        }
        return Result.success();
    }


    /**
     * 获取差异的详单
     * 所有的---供应商的,采购的,门店的---只要是有差异就获取---还有配送中心的呢
     */
    @GetMapping("/getCyDetailByOrderId")
    public Result getCyDetailByOrderId(long orderId, int uid) {
        int roleType = roleService.getRoleTypeByUid(uid);
        Order order = orderService.getById(orderId);
        List<OrderItem> list_result = new ArrayList<>();
        order.setList_items(list_result);
        //1.查询所有详单
        List<OrderItem> list_items = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", orderId));
        BigDecimal order_sum = new BigDecimal("0");
        for (OrderItem item : list_items) {
            //查看原始单据是否有对账价格--有的话,说明已完成对账了
            if (!StrUtil.isEmptyIfStr(item.getDzPrice())) {
                //计算单据价格
                BigDecimal item_sum = new BigDecimal(item.getActualCount()).multiply(new BigDecimal(item.getDzPrice())).setScale(1, BigDecimal.ROUND_DOWN);
                item.setSum(item_sum.toPlainString());
                order_sum = order_sum.add(item_sum);
                continue;
            }
            //计算单据价格
            BigDecimal item_sum = new BigDecimal(item.getActualCount()).multiply(new BigDecimal(item.getActualPrice())).setScale(1, BigDecimal.ROUND_DOWN);
            item.setSum(item_sum.toPlainString());
            order_sum = order_sum.add(item_sum);


            //1.从对账池中获取当前商品的对账记录
            List<OrderItemDzs> list_dzs = orderItemDzsService.list(new QueryWrapper<OrderItemDzs>().eq("ysItemId", item.getId()));
            //结果是要获取有差异的
            //1.还没有对账
//            if (list_dzs.isEmpty()){
//                continue;
//            }
            //2.查看是否对账完成了---item中有对账价格--那么也是完成的---上面判断了
            //3.有对账记录---说明对账还没有结束---要是结束的话,上面就截断了
            if (!list_dzs.isEmpty()){
                int cyStarter = 0; //发起方--------第一条是谁---谁就是发起方
                //1.获取第一条--查看是谁发起的
                OrderItemDzs dzs_first = list_dzs.get(0);
                //这个就是发起方
                cyStarter = dzs_first.getRoleType();
                //获取最后一条主张价格的记录
                List<OrderItemDzs> list_jueju = list_dzs.stream().filter(dzjl -> dzjl.getType() == OrderItemDzType.REQUEST).toList();
                if (!list_jueju.isEmpty()){
                    OrderItemDzs last_jueju = list_jueju.get(list_jueju.size() - 1);
                    //设置信息
                    item.setCyStarter(cyStarter);
                    item.setDzPrice(last_jueju.getDzPrice());
                    int dzState = roleType == cyStarter ? DzState.REJECT : DzState.REJECT_BD;
                    item.setDzState(dzState);
                    list_result.add(item);
                }

            }
        }
        if (roleType == RoleType.MD) { //门店
            order.setDjTitle(order.getMdId() > 0 ? order.getSupplierName() :"配送中心");
        } else if (roleType == RoleType.GYS) {//供应商
            if (order.getMdId() > 0){
                Dept dept = deptService.getById(order.getMdId());
                order.setDjTitle(dept.getDeptName());
            }else{
                order.setDjTitle("配送中心");
            }

        }else if (roleType == RoleType.PSZX) {//配送中心
            if (order.getMdId() > 0){
                Dept dept = deptService.getById(order.getMdId());
                order.setDjTitle(dept.getDeptName());
            }else{
                order.setDjTitle(order.getSupplierName());
            }

        } else if (roleType == RoleType.CG) {

        }



        //设置单据价格
        order.setSum(order_sum.setScale(1, RoundingMode.DOWN).toPlainString());
        return Result.success(order);
    }

    @PostMapping("/agreenCy")
    @Transactional
    public Result agreenCy(@RequestParam("uid") int uid, @RequestBody OrderItem orderItem) {
        orderItem.setDzPs("单价" + orderItem.getDzPrice() + "完成对账");
        orderItemDzsService.generateByOrderItem(orderItem, uid);
        //更新门店商品???????
        dzFinishUpate(orderItem);
        return Result.success();
    }

    private void dzFinishUpate(OrderItem orderItem) {
        orderItemService.update(new UpdateWrapper<OrderItem>()
                .set("dzPrice", orderItem.getDzPrice())
                .eq("id", orderItem.getId()));

        //判断单据是否都完成对账了
        List<OrderItem> list = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", orderItem.getOrderId()));
        boolean dz_uncomplete = list.stream().anyMatch(item -> StrUtil.isEmptyIfStr(item.getDzPrice()));
        if (!dz_uncomplete) {
            //变更单据的状态
            boolean update = orderService.update(new UpdateWrapper<Order>()
//                    .set("state", OrderState.DZEDN)
                    .set("dzTime", DateUtils.get_hms2())
                    .eq("id", orderItem.getOrderId()));
        }
    }


    @GetMapping("/requestLogsByYsItemId")
    public Result requestLogsByYsItemId(long ysItemId) {
        List<OrderItemDzs> list = orderItemDzsService.list(new QueryWrapper<OrderItemDzs>().eq("ysItemId", ysItemId));
        list.forEach(item -> {
            String substring = item.getDzTime().substring(5);
            item.setDzTime(substring);
        });
        return Result.success(list);
    }


    //获取差异数量
    private int getCountCy(List<OrderItemDzs> list_dz_items) {
        Map<Long, List<OrderItemDzs>> map_ysOid_list = list_dz_items.stream().collect(Collectors.groupingBy(OrderItemDzs::getYsItemId));
        int count_cy = 0;
        //循环遍历map,使用增强for方式
        for (Map.Entry<Long, List<OrderItemDzs>> entry : map_ysOid_list.entrySet()) {
            List<OrderItemDzs> list_ysOid_items = entry.getValue();
            //使用列表中的最后一条记录
            OrderItemDzs dzs_last = list_ysOid_items.get(list_ysOid_items.size() - 1);

            //查找原始单---看是否已经完结了---对账结束了---查看原始单上是否有对账单价
            OrderItem orderitem_org = orderItemService.getById(dzs_last.getYsItemId());
            if (!StrUtil.isEmptyIfStr(orderitem_org.getDzPrice())) { //原始单有对账价格了
                continue; //跳过即可---不要执行下方代码了---不+1即可
            }
            if (StrUtil.isEmptyIfStr(dzs_last.getDzPrice())) {
                count_cy++;
            } else {
                float float_actualPrice = Float.parseFloat(dzs_last.getActualPrice());
                float float_dzPrice = Float.parseFloat(dzs_last.getDzPrice());
                if (float_actualPrice != float_dzPrice) {
                    count_cy++;
                } else { //价格一致---也有可能是差异---刚开始价格不一致,但是改来改去,最后改回去了
                    //判断其中是否有价格不一致的情况
                    long count_dex_time = list_ysOid_items.stream().filter(item -> Float.parseFloat(item.getActualPrice()) != Float.parseFloat(item.getDzPrice())).count();
                    if (count_dex_time > 0) { //其中是否有价格不一样的情况--有:即使最近的一样,但是以前有不一样的,那么就+1
                        count_cy++;
                    }
                }
            }
        }
        return count_cy;
    }

}
