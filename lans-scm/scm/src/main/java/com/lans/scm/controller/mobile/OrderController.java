package com.lans.scm.controller.mobile;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.*;
import com.lans.scm.json.mobile.OrderPojo;
import com.lans.scm.json.mobile.xcx.NotifyInfoPojo;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.OrderSaleState;
import com.lans.scm.util.Result;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/mobile/order")
public class OrderController {
    @Autowired
    OrderService orderService;
    @Autowired
    OrderItemService orderItemService;
    @Autowired
    DeptService deptService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    UserService userService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    RoleService roleService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    CgTemplateItemService cgTemplateItemService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    OrderChukuService orderChukuService;
    @Autowired
    OrdersSaleService ordersSaleService;
    @Autowired
    OrderItemSaleService orderItemSaleService;
    @Autowired
    GoodsService goodsService;

    /**
     * 绑定供应商
     * 配送中心-------->供货清单---->多个供货清单时----查找仓库
     * 门店----------->配送中心---->供货清单--->多个供货清单时----查找仓库
     *
     * @param order
     * @return
     */
    @PostMapping("/saveOrUpdate")
    @Transactional
    public Result saveOrUpdate(@RequestBody Order order) {
        //1.判断单据是增加还是修改
        boolean isAdd = order.getId() == null || order.getId() == 0;
        orderService.saveOrUpdate(order);
        if (isAdd) {
            //设置默认供应商
            if (roleService.isRoleByUid(order.getUid(), RoleTags.PSZX)) { //配送中心
                order.setPs("总部采购");
                orderService.updateById(order);
                //获取配送中心
                //默认使用上一次的---inventoryItems中mdId=0就是配送中心的货品
                order.getList_items().forEach(oi -> {
                    oi.setOrderId(order.getId());
                    oi.setOrderType(order.getType());
                    oi.setUpdateTime(null);
                    //设置称重单位
//                    GoodsUnit unit_weight = goodsUnitService.findGoodsUnitByType(oi.getGoodsId(), GoodsUnitType.WEIGHT.getType());
//                    oi.setUnitWeight(unit_weight.getCurrUnitName());


                    //查找总部供应商中的清单
                    List<SupplierGoods> list_supplier_goods_zb = supplierGoodsService.listZbSupplierByGoodsId(order.getEnterpriseId(), oi.getGoodsId());
                    if (!list_supplier_goods_zb.isEmpty()) {
                        SupplierGoods supplierGoods_default = list_supplier_goods_zb.stream().filter(SupplierGoods::isDefault).findFirst().orElse(null);
                        if (supplierGoods_default == null) {
                            supplierGoods_default = list_supplier_goods_zb.get(0);
                        }
                        oi.setSupplierId(supplierGoods_default.getSupplierid());
                        oi.setSupplierId2(supplierGoods_default.getSupplierid());
                        //配送中心下的单---应当只能是直送---默认就可以
                        oi.setGoodsSource(GoodsSourceType.WAREHOUSE);
                    }
                });

            } else { //厨师长,档口下单人员-----在上一个接口--已经绑定好供应商了
                order.getList_items().forEach(item -> {
                    item.setOrderId(order.getId());
                    item.setUpdateTime(null);
                    if (StrUtil.isEmptyIfStr(item.getGoodsPrice())) {
                        item.setGoodsPrice("0");
                    }
                    //设置主计量数量
                    if (item.getRatio().compareTo(BigDecimal.ONE) == 0) {//比例是1那么就是主计量单位
                        item.setBaseOrderCount(new BigDecimal(item.getOrderCount()));
                        item.setBaseUnitName(item.getUnit());
                        item.setBasePrice(new BigDecimal(item.getGoodsPrice()));

                    } else {
                        item.setBaseOrderCount(new BigDecimal(item.getOrderCount()).multiply(item.getRatio()));
                        item.setBasePrice(new BigDecimal(item.getGoodsPrice()).divide(item.getRatio(),1,RoundingMode.DOWN));
                        //查找主计量
                        Unit unit = goodsUnitService.findUnitByType(item.getGoodsId(), GoodsUnitType.BASE.getType());
                        item.setBaseUnitName(unit.getName());

                        //第二单位设置
                    }


                });
            }
        }
        orderItemService.saveOrUpdateBatch(order.getList_items());
        return Result.success();
    }

    /**
     * 查询下单人的单据---查最新的16条
     * last:在sql语句后面，添加一段话
     * 需要判断角色----档口---厨师长
     */
    @GetMapping("/listByRole")
    public Result listByRole(int uid, String plainTime) {

        List<Order> list = new ArrayList<>();
        User user = userService.getById(uid);
        //判断是档口还是厨师长
        if (roleService.isRoleByUid(uid, RoleTags.DKDHY)) {
            //档口
            list = orderService.list(new QueryWrapper<Order>()
                    .eq("uid", uid)
                    .eq("type", OrderType.SG)
                    .like("plainTime", plainTime)
                    .orderByDesc("id")
            );
        } else if (roleService.isRoleByUid(uid, RoleTags.CSZ)) {
            //获取当前用户的门店
            //1.获取当前门店下的单据
            list = orderService.list(new QueryWrapper<Order>()
                    .eq("mdId", user.getDeptId())
                    .eq("type", OrderType.SG)
//                    .eq("type", OrderType.CGYS)
                    .like("plainTime", plainTime)
                    .orderByDesc("id"));
            //可删除
        } else if (roleService.isRoleByUid(uid, RoleTags.PSZX)) {//配送中心---只获取他的采购单
            //1.获取配送中心的单据--依据uid就可以获取
            list = orderService.list(new QueryWrapper<Order>()
                    .eq("uid", uid)
                    .eq("mdId", 0)
                    .eq("deptId", user.getDeptId())
                    .eq("type", OrderType.SG)
                    .like("plainTime", plainTime)
                    .orderByDesc("id")
            );
        }
        //计算金额与状态
        list.forEach(order -> {
            List<OrderItem> list_items = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", order.getId()));
            String totalMoney = orderItemService.calTotalMoney(list_items);
            long count_weight = list_items.stream().filter(item -> item.getState() == OrderItemState.WEIGHTDJ || item.getState() == OrderItemState.WEIGHTBACKDJ).count();
            long count_weight_back = list_items.stream().filter(item -> item.getState() == OrderItemState.WEIGHTBACKDJ).count();
            //有几个已下发，有几个已验收
            order.setSum(totalMoney);
            order.setCount_weight(count_weight);
            order.setCount_weight_back(count_weight_back);
            //门店
            Dept dept = deptService.getById(order.getMdId());
            if (dept == null) {
                order.setMdName("采购订单");
            } else {
                order.setMdName(dept.getDeptName());

            }
        });
        return Result.success(list);
    }

    @GetMapping("/listMdPurchaseOrder")
    public Result listMdPurchaseOrder(int uid, String plainTime) {
        List<Order> list = new ArrayList<>();
        if (roleService.isRoleByUid(uid, RoleTags.CSZ)) {
            //获取当前用户的门店
            User user = userService.getById(uid);
            //1.获取当前门店下的单据
            list = orderService.list(new QueryWrapper<Order>()
                    .eq("mdId", user.getDeptId())
//                    .eq("type", OrderType.CGYS)
                    .eq("type", OrderType.YS)
                    .like("plainTime", plainTime)
                    .orderByDesc("id"));
        }
        //计算金额与状态
        list.forEach(order -> {
            List<OrderItem> list_items = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", order.getId()));
            String totalMoney = orderItemService.calTotalMoney(list_items);
//            long count_weight_back = list_items.stream().filter(item -> item.getState() == OrderItemState.WEIGHTBACKDJ).count();
            long count_weight_back = list_items.stream().filter(item -> !StrUtil.isEmptyIfStr(item.getYsTime())).count();
            //有几个已下发，有几个已验收
            order.setSum(totalMoney);
            order.setCount_weight_back(count_weight_back);
            //门店
            Dept dept = deptService.getById(order.getMdId());
            if (dept == null) {
                order.setMdName("采购订单");
            } else {
                order.setMdName(dept.getDeptName());

            }
        });
        return Result.success(list);
    }

    //可删除
    @GetMapping("/listPszxPurchaseOrder")
    public Result listPszxPurchaseOrder(int uid, String plainTime) {
        List<Order> list = new ArrayList<>();
        User user = userService.getById(uid);
        if (roleService.isRoleByUid(uid, RoleTags.PSZX)) {
            list = orderService.list(new QueryWrapper<Order>()
                    .eq("uid", uid)
                    .eq("deptId", user.getDeptId())
                    .like("plainTime", plainTime)
                    .eq("type", OrderType.CGYS)//配送中心的采购单进行了关单
                    .orderByDesc("id")
            );
        }
        //计算金额与状态
        list.forEach(order -> {
            List<OrderItem> list_items = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", order.getId()));
            String totalMoney = orderItemService.calTotalMoney(list_items);
            long count_weight_back = list_items.stream().filter(item -> item.getState() == OrderItemState.WEIGHTBACKDJ).count();
            //有几个已下发，有几个已验收
            order.setSum(totalMoney);
            order.setCount_weight_back(count_weight_back);
        });
        return Result.success(list);
    }


    @GetMapping("/listnotiyinfo")
    public Result listnotiyinfo(int uid, String plainTime) {
        NotifyInfoPojo pojo = new NotifyInfoPojo();
        User user = userService.getById(uid);
        if (roleService.isRoleByUid(uid, RoleTags.CSZ)) {
            //获取当前用户的门店
            //1.获取当前门店下的单据
            List<Order> list_md_orders = orderService.list(new QueryWrapper<Order>()
                    .eq("mdId", user.getDeptId())
                    .eq("type", OrderType.SG)
                    .like("plainTime", plainTime)
                    .orderByDesc("id"));
            if (!list_md_orders.isEmpty()) {
                //原始订单数
                pojo.setAllOrderCount(list_md_orders.size());
                //未审核订单数
                long count_un_ys = list_md_orders.stream().filter(order -> order.getState() == OrderState.INIT).count();
                pojo.setUnCheckOrderCount(count_un_ys);
            }

        } else if (roleService.isRoleByUid(uid, RoleTags.PSZX)) {
            //1.获取配送中心下的订单
            List<Order> list_pszx_orders = orderService.list(new QueryWrapper<Order>()
                    .eq("uid", uid)
                    .like("plainTime", plainTime)
//                    .eq("type", OrderType.CG)
                    .eq("type", OrderType.SG)
                    .eq("deptId", user.getDeptId())
//                    .eq("state", OrderState.INIT)
                    .orderByDesc("id"));
            if (!list_pszx_orders.isEmpty()) {
//                pojo.setUnCheckOrderCount(list_pszx_uncheck_orders.size());

                //原始订单数
                pojo.setAllOrderCount(list_pszx_orders.size());
                //未审核订单数
                long count_un_ys = list_pszx_orders.stream().filter(order -> order.getState() == OrderState.INIT).count();
                pojo.setUnCheckOrderCount(count_un_ys);
            }
        }
        return Result.success(pojo);
    }

    @GetMapping("/findById")
    public Result findById(@RequestParam("orderId") long orderId) {
        Order order = orderService.getOne(new QueryWrapper<Order>().eq("id", orderId));
        Dept dept = deptService.getById(order.getMdId());
        order.setMdName(dept != null ? dept.getDeptName() : "采购订单");
        List<OrderItem> list_orderitems = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", orderId));
        // 计算金额
        list_orderitems.forEach(item -> {
            if (!StrUtil.isEmptyIfStr(item.getGoodsPrice())) {
//                String sum = new BigDecimal(item.getOrderCount()).multiply(new BigDecimal(item.getGoodsPrice())).setScale(1, BigDecimal.ROUND_DOWN).toPlainString();
                String sum = item.getBaseOrderCount().multiply(item.getBasePrice()).setScale(1, RoundingMode.HALF_UP).toPlainString();
                item.setSum(sum);
            }
        });
        order.setList_items(list_orderitems);
        String totalMoney_order = orderItemService.calTotalMoney(list_orderitems);
        order.setSum(totalMoney_order);
        return Result.success(order);
    }


    /**
     * 需要进行角色区分
     * 厨师长：只能生成自己门店下的单据
     * 采购：所有门店下的单据
     * 给电子秤生成单据
     * 每关单一次，生成一个单子
     */

    //只能是门店--并且肯定是同一个店的
    @PostMapping("/generateWeightorders")
    @Transactional(rollbackFor = Exception.class)
    public Result generateWeightorders(@RequestParam("uid") Integer uid, @RequestBody List<OrderPojo> list_pojos) {


        //只有门店端--并且是只有一家门店的---将直送的过滤出来
        List<OrderItem> list_items = list_pojos.stream()
                .flatMap(pojo -> pojo.getList_orderitems().stream())
//                .filter(item -> item.getGoodsSource() == GoodsSourceType.WAREHOUSE) //所有的都进行排列
                .toList();

        User user = userService.getById(uid);
        Integer mdid = user.getMdId();
        Dept dept_md = deptService.getById(mdid);//查询门店
        String plainTime = list_pojos.get(0).getPlainTime();
        //1.获取配送中心
        Supplier supplier_pszx = supplierService.getPszx(user.getEnterpriseId());
        //4.根据供应商进行分组
        Map<Integer, List<OrderItem>> map_supplierId_items = list_items.stream().collect(Collectors.groupingBy(OrderItem::getSupplierId));
        int index = 0;
        //后续使用的
//        ArrayList<Order> list_pszx_orders = new ArrayList<>();
        //配送中心----肯定是只有一个订单
//        Order order_pszx = null;


        ArrayList<Order> list_orders = new ArrayList<>();
        for (Map.Entry<Integer, List<OrderItem>> entry_1 : map_supplierId_items.entrySet()) {
            Integer supplierId = entry_1.getKey();
            List<OrderItem> list_supplier_md_items = entry_1.getValue();

            //6.生成订单
            Supplier supplier = supplierService.getById(supplierId);

            //1.生成订单
            Order order = new Order();
            order.setLinkman(dept_md.getManager());//联系人：门店负责人
            order.setLikmanmobile(dept_md.getPhone());//联系电话：为门店的联系电话
            order.setDeptId(mdid);//所属部门
            order.setDeptName(dept_md.getDeptName());

            order.setCode("CGDD" + DateUtils.get_hms() + mdid + (index++));

            order.setPlainTime(DateUtils.string2date(plainTime)); //预计到货时间
            order.setCreateTime(new Date());
            order.setEnterpriseId(supplier.getEnterpriseId());//设置企业id


            order.setUid(uid); //应当是采购的id吗？？？？
            order.setSupplierId(supplierId);
            order.setSupplierName(supplier.getSupplierName());


            //新增设置---此处查出来的都是直送的--代送的让配送中心来关单了
//            order.setSupplierId2(supplierId);
//            order.setSupplierName2(supplier.getSupplierName());


            order.setMdId(mdid);//门店id
            //获取关联的订单---只是涉及到了这些单据，并不是完全包裹
            String list_order_ids = list_supplier_md_items.stream().map(oi -> oi.getOrderId() + "").distinct().collect(Collectors.joining(","));
            order.setSubids(list_order_ids); //子级order的ids
            order.setState(OrderState.INIT);
//            order.setType(OrderType.CGYS);
            order.setType(OrderType.CG);
            order.setCreateBy(user.getNickname());
            //2.构建详单
            List<OrderItem> list_items_hb = orderItemService.handler_hb_bygoodsid3(list_supplier_md_items);
            //先判断是否所有订货单位都一样呢

            order.setCount(list_items_hb.size() + "");


            //1. 需要入库的仓库进行绑定-----将是配送中心的订单摘取出来
            int deliveryType = DeliveryType.NOSETTING;
            if (order.getSupplierId() == supplier_pszx.getId()) { //供应商是配送中心---需要判断入的是总部仓库还是门店仓库
//                order.setList_items(list_items_hb);
//                order_pszx = order;
                /**
                 * 门店与总部是否有结算关系----
                 * 有的话,门店自己付钱,入门店自己的仓库
                 * 没有的话,就是总部付钱,入总部的昂库
                 */
                order.setMd2ZbSettleFlag(dept_md.isMd2ZbSettleFlag());
            } else {
                deliveryType = DeliveryType.ZHISONG;
            }
            orderService.save(order);

            for (OrderItem item : list_items_hb) {
                item.setOrderType(order.getType());
                item.setPsCount(item.getOrderCount());
                item.setDeptId(order.getDeptId());
                item.setOrderId(order.getId());
                item.setDeliveryType(deliveryType);

                //如果是自营的--那么配送方式---直接就是直送--因为电子秤验收时候会进行校验--所以这里是需要的

            }
            orderItemService.saveBatch(list_items_hb);


            order.setList_items(list_items_hb);
            list_orders.add(order);
        }
        //5.关闭详单，关闭订单
        //1.给原始详单设置状态
        list_items.forEach(item -> {
            //1.更改详单
            item.setState(OrderItemState.WEIGHTDJ);
            orderItemService.updateById(item);
            //2.查看详单上的订单是否都已成了weihtdj状态
            List<OrderItem> list_items_origin = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", item.getOrderId()));
            if (list_items_origin.stream().allMatch(item_origin -> item_origin.getState() == OrderItemState.WEIGHTDJ)) {
                orderService.update(new UpdateWrapper<Order>().eq("id", item.getOrderId()).set("state", OrderState.WEIGHTDJ));
            }
        });

        //子线程中生成采购单/销售单----只针对总部生成
//        createSaleOrder( user, order_pszx);

        creatAttachOrder(user, list_orders);

        return Result.success();
    }

    @Async(value = "cachedExecutorService")
    @Transactional(rollbackFor = Exception.class)
    public void creatAttachOrder(User cszUser, List<Order> list_orders) {
        Supplier supplier_pszx = supplierService.getPszx(cszUser.getEnterpriseId());
        for (Order order_cg : list_orders) {
            //1.生成验收单
            Order order_ys = new Order();
            //2.进行拷贝
            BeanUtils.copyProperties(order_cg, order_ys, "id");
            order_ys.setType(OrderType.YS);
            order_ys.setRelationId(order_cg.getId());

            orderService.save(order_ys);

            //采购单---进行关联
            orderService.lambdaUpdate()
                    .eq(Order::getId, order_cg.getId())
                    .set(Order::getRelationId, order_ys.getId())
                    .update();


            ArrayList<OrderItem> list_item_ys = new ArrayList<>();
            List<OrderItem> list_items = order_cg.getList_items();
            for (OrderItem item : list_items) {
                OrderItem item_ys = new OrderItem();
                BeanUtils.copyProperties(item, item_ys, "id"); //多单位--拷贝过去了
                item_ys.setOrderId(order_ys.getId());
                item_ys.setRelationItemId(item.getId());
                item_ys.setOrderType(OrderType.YS);
                orderItemService.save(item_ys);

                orderItemService.lambdaUpdate()
                        .eq(OrderItem::getId, item.getId())
                        .set(OrderItem::getRelationItemId, item_ys.getId())
                        .update();

                list_item_ys.add(item_ys);
            }

            if (order_cg.getSupplierId() == supplier_pszx.getId()) {
                order_ys.setList_items(list_item_ys);
                //生成销售订单
                createSaleOrder(cszUser, order_ys);
            }

        }

    }


    //这里自动携带了事务
    //user---这里是小程序关单的人----理论就是厨师长
    @Async(value = "cachedExecutorService")
    @Transactional(rollbackFor = Exception.class)
    public void createSaleOrder(User cszUser, Order order_pszx) {
        List<OrderItem> list_items = order_pszx.getList_items();
        if (list_items.isEmpty()) {
            return;
        }

        Dept dept_md = deptService.getById(cszUser.getMdId());

        Dept dept_pszx = deptService.getPszxDept(cszUser.getEnterpriseId());


        //1.获取goods
        ArrayList<Goods> list_goods = new ArrayList<>();
        list_items.forEach(item -> {
            Goods goods = goodsService.getById(item.getGoodsId());
            item.setGoods(goods);
            list_goods.add(goods);
        });

//        BigDecimal count_ccp = new BigDecimal("0");
//        BigDecimal count_bcp = new BigDecimal("0");
//        BigDecimal count_gift = new BigDecimal("0");
//        //2. 产成品的数量
//        for (Goods goods : list_goods) {
//            if (goods.getSaleType() == SaleTypes.CCP){
//                count_ccp = count_ccp.add(goods.getOrder_count());
//            }else if (goods.getSaleType() == SaleTypes.BCP){
//                count_bcp = count_bcp.add(goods.getOrder_count());
//            }else if (goods.getSaleType() == SaleTypes.GIFT){
//                count_gift = count_gift.add(goods.getOrder_count());
//            }
//        }


        //1.预计到货日期--要求到货日期-----就是交货日期
        Date plainTime = order_pszx.getPlainTime();


        //2.构建销售单
        OrdersSale ordersSale = new OrdersSale();


        String code = "XSDDM" + DateUtils.get_hms();
        ordersSale.setCode(code);


//        ordersSale.setCount(count_ccp); //产成品数量
//        ordersSale.setCountBcp(count_bcp);//半成品数量
//        ordersSale.setCountGift(count_gift);//赠品数量


        ordersSale.setCreateBy(cszUser.getNickname());
        ordersSale.setEnterpriseId(cszUser.getEnterpriseId());
        ordersSale.setLinkman(cszUser.getNickname());
        ordersSale.setLinkphone(cszUser.getMobile());
        ordersSale.setDeliveryDate(plainTime);
        //数量
        ordersSale.setCount(new BigDecimal(order_pszx.getList_items().size()));
        ordersSale.setCountTotal(ordersSale.getCount().longValue());
        //绑定门店信息
        ordersSale.setMdId(cszUser.getMdId());
        ordersSale.setMdName(dept_md.getDeptName());
        //同步客户信息
        ordersSale.setCustomerId(cszUser.getMdId());
        ordersSale.setCustomerName(dept_md.getDeptName());
        ordersSale.setCustomerAddress(dept_md.getAddress());

        ordersSale.setFromMdOrderId(order_pszx.getId());

        boolean md2ZbSettleFlag = dept_md.isMd2ZbSettleFlag();
        //1.门店与总部有结算关系---那么结算机构就是门店
        if (md2ZbSettleFlag) {
//            ordersSale.setSettleDeptId(dept_md.getId());
//            ordersSale.setSettleDeptName(dept_md.getDeptName());

            ordersSale.setSettleCustomerId(dept_md.getId());
            ordersSale.setSettleCustomerName(dept_md.getDeptName());


        } else {//2.门店与总部没有结算关系---那么这个订单的结算机构就是总部
//            ordersSale.setSettleDeptId(dept_pszx.getId());
//            ordersSale.setSettleDeptName(dept_pszx.getDeptName());

            ordersSale.setSettleCustomerId(dept_pszx.getId());
            ordersSale.setSettleCustomerName(dept_pszx.getDeptName());
            //3.回写订单中价格为0
            order_pszx.getList_items().forEach(item -> {
                //需要查找
                item.setGoodsPrice("0.0");
            });
            orderItemService.updateBatchById(order_pszx.getList_items());
        }
        ordersSaleService.save(ordersSale);


        BigDecimal orderSum = new BigDecimal("0");
        for (OrderItem orderItem : order_pszx.getList_items()) {
//            Goods goods = goodsService.getById(orderItem.getGoodsId());
            Goods goods = orderItem.getGoods();

            OrderItemSale orderItemSale = new OrderItemSale();
            orderItemSale.setOrderId(ordersSale.getId());
            orderItemSale.setGoodsId(orderItem.getGoodsId());
            orderItemSale.setGoodsName(orderItem.getGoodsName());
            orderItemSale.setGoodsSpec(orderItem.getGoodsSpec());
            orderItemSale.setGoodsUnit(orderItem.getUnit());
            orderItemSale.setCustomerName(dept_md.getDeptName());
            //设置销售需要的属性
            orderItemSale.setSn(goods.isSn());
            //materialTypes
            orderItemSale.setMaterialTypes(goods.getMaterialTypes());
            orderItemSale.setSaleType(goods.getSaleType());
            orderItemSale.setPurchaseState(OrderSaleState.PURCHASE_INIT);

            //设置关联关系
            BigDecimal price = new BigDecimal(orderItem.getGoodsPrice());
            BigDecimal orderCount = new BigDecimal(orderItem.getOrderCount());
            BigDecimal itemSum = price.multiply(orderCount);
            orderItemSale.setPrice(price);

            //设置门店id
            orderItemSale.setMdId(dept_md.getId());
            orderItemSale.setCustomerId(dept_md.getId());
            orderItemSale.setFromOrderItemId(orderItem.getId());
            orderItemSale.setFromOrderItemIds(orderItem.getSubids());

            //绑定结算信息
            orderItemSale.setSettleCustomerId(ordersSale.getSettleCustomerId());
            orderItemSale.setSettleCustomerName(ordersSale.getSettleCustomerName());

            orderItemSale.setMultiUnit(orderItem.isMultiUnit());//多单位传递
            orderItemSale.setOrderCount(orderCount);
            orderItemSale.setDeliveryDate(plainTime);
            orderItemSale.setItemSum(itemSum);
            orderItemSale.setOrderId(ordersSale.getId());

            orderItemSale.setEnterpriseId(dept_md.getEnterpriseId());

            //spu绑定
            if (goods.getPid() != null) {
                Goods goods_spu = goodsService.getById(goods.getPid());
                if (goods_spu != null) {
                    orderItemSale.setSpuId(goods_spu.getId());
                    orderItemSale.setSpuName(goods_spu.getName());
                }
            }
            //状态绑定
            if (goods.getMaterialTypes().contains(MaterialTypes.PURCHASE + "")) {
                orderItemSale.setPurchaseState(OrderSaleState.PURCHASE_INIT);
            } else if (goods.getMaterialTypes().contains(MaterialTypes.PROCESSSELF + "") || goods.getMaterialTypes().contains(MaterialTypes.PROCESSOUT + "")) {
                orderItemSale.setProcessState(OrderSaleState.PROCESS_INIT);
            }


            orderItemSaleService.save(orderItemSale);
            orderSum = orderSum.add(itemSum);
        }

        //更新总价
        ordersSaleService.lambdaUpdate()
                .set(OrdersSale::getSum, orderSum)
                .eq(OrdersSale::getId, ordersSale.getId()).update();

    }

    /**
     * 配送中心端----给代送的货品重新选择供应商----
     */
    @PostMapping("/generateWeightordersPs")
    @Transactional
    public Result generateWeightordersPs(@RequestParam("uid") Integer uid,
                                         @RequestParam("dailyXj") boolean dailyXj,
                                         @RequestBody List<OrderPojo> list_pojos) {

        //能进入到关单这里的---一定是代送中心---未处理的
        List<OrderItem> list_items = new ArrayList<>();
        User user = userService.getById(uid);
        Supplier supplier_pszx = supplierService.getPszx(user.getEnterpriseId());
        String plainTime = list_pojos.get(0).getPlainTime();


        //能进到这里--说明是配送中心--代送---未处理的单据
        for (OrderPojo pojo : list_pojos) {
            //1.代送--未处理
            List<OrderItem> items = orderItemService.list(new QueryWrapper<OrderItem>()
                    .eq("supplierId", supplier_pszx.getId())
                    .eq("supplierId2", pojo.getSupplierId())
                    .eq("orderType", OrderType.SG)
                    .eq("state", OrderState.INIT) //只显示未处理的
                    .eq("goodsSource", GoodsSourceType.EXTERPURCHASE)//未处理的代送
                    .eq("dailyXj", dailyXj) //需要区分是否需要日询价的
                    .like("plainTime", pojo.getPlainTime())
                    .orderByDesc("id"));
//            List<OrderItem> items = orderItemService.list(new QueryWrapper<OrderItem>()
//                    .eq("plainTime", pojo.getPlainTime())
//                    .eq("supplierId2", pojo.getSupplierId()) //
//                    .eq("goodsSource", goodsSource.FORWARD) //只筛选出代送的进行---重新生成订单即可
//                    .eq("orderType", OrderType.SG));
            list_items.addAll(items);
        }


        //4.根据供应商进行分组
        Map<Integer, List<OrderItem>> map_supplierId_items = list_items.stream().collect(Collectors.groupingBy(OrderItem::getSupplierId2));
        int index = 0;
        for (Map.Entry<Integer, List<OrderItem>> entry_1 : map_supplierId_items.entrySet()) {
            Integer supplierId2 = entry_1.getKey();
            List<OrderItem> list_supplier_items = entry_1.getValue();
            //5.根据门店进行分组
            Map<Integer, List<OrderItem>> map_supplier_md_items = list_supplier_items.stream().collect(Collectors.groupingBy(OrderItem::getMdId));
            for (Map.Entry<Integer, List<OrderItem>> entry : map_supplier_md_items.entrySet()) {
                Integer mdid = entry.getKey();
                List<OrderItem> list_md_items = entry.getValue();

                //6.生成订单
                Supplier supplier = supplierService.getById(supplierId2);
                Dept dept = deptService.getById(mdid);


                //1.生成订单
                Order order = new Order();
                if (dept != null) { //门店,档口的单据
                    order.setLinkman(dept.getManager());//联系人：门店负责人
                    order.setLikmanmobile(dept.getPhone());//联系电话：为门店的联系电话
                    order.setDeptId(mdid);//所属部门
                    order.setDeptName(dept.getDeptName());
                }

                //设置是否是经过询价后的单据
                order.setDailyXj(dailyXj);
                //配送中心关的单
                order.setCode("CGYSE" + DateUtils.get_hms() + mdid + (index++));//cgyse---门店->配送中心->外采

                order.setPlainTime(DateUtils.string2date(plainTime)); //预计到货时间
                order.setCreateTime(new Date());
                order.setEnterpriseId(supplier.getEnterpriseId());//设置企业id
                order.setPs("日配采购");//备注
                order.setUid(uid); //应当是采购的id吗？？？？
                order.setSupplierId(supplier_pszx.getId());
                order.setSupplierId2(supplierId2);
                order.setSupplierName(supplier_pszx.getSupplierName());
                order.setSupplierName2(supplier.getSupplierName());
                order.setMdId(mdid);//门店id
                //获取关联的订单---只是涉及到了这些单据，并不是完全包裹
                String list_order_ids = list_md_items.stream().map(oi -> oi.getOrderId() + "").distinct().collect(Collectors.joining(","));
                order.setSubids(list_order_ids); //子级order的ids
                order.setState(OrderState.INIT);
                order.setType(OrderType.CGYS);
                order.setCreateBy(user.getNickname());
                //2.构建详单
                List<OrderItem> list_items_hb = orderItemService.handler_hb_bygoodsid2(list_md_items);

                order.setCount(list_items_hb.size() + "");
                orderService.save(order);
                list_items_hb.forEach(item -> {
                    //item的supplierId2----在handler_hb_bygoodsid2中已处理
                    item.setOrderType(OrderType.CGYS);
                    item.setPsCount(item.getOrderCount());
                    item.setOrderId(order.getId());
                });
                orderItemService.saveBatch(list_items_hb);
            }
        }
        //5.关闭详单，关闭订单
        //1.给原始详单设置状态
        list_items.forEach(item -> {
            //1.更改详单
            item.setState(OrderItemState.WEIGHTDJ);
            orderItemService.updateById(item);
            //2.查看详单上的订单是否都已成了weihtdj状态
            List<OrderItem> list_items_origin = orderItemService.list(new QueryWrapper<OrderItem>().eq("orderId", item.getOrderId()));
            if (list_items_origin.stream().allMatch(item_origin -> item_origin.getState() == OrderItemState.WEIGHTDJ)) {
                orderService.update(new UpdateWrapper<Order>().eq("id", item.getOrderId()).set("state", OrderState.WEIGHTDJ));
            }
        });
        return Result.success();
    }

    /**
     * pc上配送中心给门店日采的设置供应商后---进行关单
     */
//    @PostMapping("/generateWeightordersPs2")
//    @Transactional
//    public Result generateWeightordersPs2(@RequestBody List<OrderItem> list_collectItems) {
//        //list_collectItems---是多家门店的汇总详单
//
//        User user = LansTools.getUser();
//        Supplier supplier_pszx = supplierService.getPszx(user.getEnterpriseId());
//
//        //4.1有上午下午之分
//        Map<Date, List<OrderItem>> map_date_ampm_list = list_collectItems.stream().collect(Collectors.groupingBy(OrderItem::getPlainTime));
//        map_date_ampm_list.forEach((date, list_ampm_items) -> {
//            //4.根据供应商进行分组
//            Map<Integer, List<OrderItem>> map_supplierId_items = list_ampm_items.stream().collect(Collectors.groupingBy(OrderItem::getSupplierId2));
//            int index = 0;
//            for (Map.Entry<Integer, List<OrderItem>> entry_1 : map_supplierId_items.entrySet()) {
//                Integer supplierId2 = entry_1.getKey();
//                List<OrderItem> list_supplier_items = entry_1.getValue();
//                //5.根据门店进行分组
//                Map<Integer, List<OrderItem>> map_supplier_md_items = list_supplier_items.stream().collect(Collectors.groupingBy(OrderItem::getMdId));
//                for (Map.Entry<Integer, List<OrderItem>> entry : map_supplier_md_items.entrySet()) {
//                    Integer mdid = entry.getKey();
//                    List<OrderItem> list_md_items = entry.getValue();
//
//                    //6.生成订单
//                    Supplier supplier = supplierService.getById(supplierId2);
//                    Dept dept = deptService.getById(mdid);
//
//
//                    //1.生成订单
//                    Order order = new Order();
//                    if (dept != null) { //门店,档口的单据
//                        order.setLinkman(dept.getManager());//联系人：门店负责人
//                        order.setLikmanmobile(dept.getPhone());//联系电话：为门店的联系电话
//                        order.setDeptId(mdid);//所属部门
//                        order.setDeptName(dept.getDeptName());
//                    }
//                    //配送中心关的单
//                    order.setCode("CGYSRP" + DateUtils.get_hms() + mdid + (index++));
//
//                    order.setPlainTime(date); //预计到货时间
//                    order.setCreateTime(new Date());
//                    order.setEnterpriseId(supplier.getEnterpriseId());//设置企业id
//                    order.setPs("日配采购");//备注
//                    order.setUid(user.getId()); //应当是采购的id吗？？？？
//                    order.setSupplierId(supplier_pszx.getId());
//                    order.setSupplierId2(supplierId2);
//                    order.setSupplierName(supplier_pszx.getSupplierName());
//                    order.setSupplierName2(supplier.getSupplierName());
//                    order.setMdId(mdid);//门店id
//                    //获取关联的订单---只是涉及到了这些单据，并不是完全包裹
//                    String list_order_ids = list_md_items.stream().map(oi -> oi.getOrderId() + "").distinct().collect(Collectors.joining(","));
//                    order.setSubids(list_order_ids); //子级order的ids
//                    order.setState(OrderState.INIT);
//                    order.setType(OrderType.CGYS);
//                    order.setCreateBy(user.getNickname());
//                    //2.构建详单----这里的数据不需要合并---已经是合并过的
//
////                    List<OrderItem> list_items_hb = orderItemService.handler_hb_bygoodsid2(list_md_items);
////                    order.setCount(list_items_hb.size() + "");
//                    order.setCount(list_md_items.size() + "");
//                    orderService.save(order);
//
//                    list_md_items.forEach(item -> {
//                        //1.更改详单
//                        item.setId(null); //进行复位--方柏霓saveBatch
//                        item.setOrderType(OrderType.CGYS);
//                        item.setPsCount(item.getOrderCount());
//                        item.setOrderId(order.getId());
//
//                        //2.更改旧单据上状态---只更改state
//                        boolean update = orderItemService.update(new LambdaUpdateWrapper<OrderItem>()
//                                .set(OrderItem::getState, OrderItemState.WEIGHTDJ)
//                                .inSql(OrderItem::getId, item.getSubids()));
//                    });
//                    orderItemService.saveBatch(list_md_items);
//                }
//            }
//        });
//        return Result.success();
//    }
    @PostMapping("/generateWeightordersPsPcBuHuo")
    @Transactional
    public Result generateWeightordersPsPcBuHuo(@RequestParam("plainTime") String plainTime, @RequestBody List<OrderItem> list_items) {

        //1.先创建订单
        User user = LansTools.getUser();//企业账号登陆着---uid不可使用这个
        int enterPriseId = LansTools.getEnterPriseId();
        //1.获取配送中心
        Supplier supplier_pszx = supplierService.getPszx(enterPriseId);
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, enterPriseId).get(0);
        Map<Integer, List<OrderItem>> map_supplierId_list = list_items.stream().collect(Collectors.groupingBy(item -> item.getBuhuoPojo().getSupplierId()));
        Date plain_time_date = DateUtils.string2date2(plainTime);
        int index = 1;
        for (Map.Entry<Integer, List<OrderItem>> entry_1 : map_supplierId_list.entrySet()) {
            Integer supplierId = entry_1.getKey();
            List<OrderItem> list_supplier_items = entry_1.getValue();
            Supplier supplier = supplierService.getById(supplierId);
            //一个供应商一个单子
            Order order = new Order();
            order.setLinkman(dept_pszx.getManager());
            order.setLikmanmobile(dept_pszx.getPhone());
            order.setDeptId(dept_pszx.getId());
            order.setCount(list_supplier_items.size() + "");
            order.setDeptName(dept_pszx.getDeptName());
            order.setCode("CG" + DateUtils.get_hms() + dept_pszx.getId() + user.getId() + (index++));
            order.setPlainTime(plain_time_date);
            order.setPs("仓配补货");
            order.setCreateTime(new Date());
            order.setEnterpriseId(enterPriseId);//设置企业id
            order.setUid(supplier_pszx.getId()); //等价与supplier_pszx
            order.setSupplierId(supplierId);
            order.setSupplierName(supplier.getSupplierName());
            order.setSupplierId2(supplierId);
            order.setSupplierName2(supplier.getSupplierName());
            order.setState(OrderState.INIT);
//            order.setType(OrderType.CGYS);
            order.setType(OrderType.CGYS_P);
            order.setCreateBy(user.getNickname());

            orderService.save(order);
            //构建详单
            list_supplier_items.forEach(orderItem -> {
                OrderItem item = new OrderItem();
                item.setGoodsName(orderItem.getGoodsName());
                item.setGoodsSpec(orderItem.getGoodsSpec());
                item.setGoodsPrice(orderItem.getBuhuoPojo().getGoodsPrice());
                item.setGoodsCode(orderItem.getGoodsCode());
                item.setGoodsType(orderItem.getGoodsType());
                item.setGoodsId(orderItem.getGoodsId());
                item.setOrderCount(orderItem.getBuhuoPojo().getBuhuoCount());
                item.setOrderId(order.getId());
                item.setState(OrderItemState.INIT);
//                item.setOrderType(OrderType.CGYS);
                item.setOrderType(OrderType.CGYS_P);
                item.setPlainTime(plain_time_date);
                item.setSupplierId(supplierId);
                item.setUnit(orderItem.getUnit());
                item.setUnitWeight(orderItem.getUnitWeight());
                item.setEnterpriseId(enterPriseId);
                item.setRatio(orderItem.getRatio());
                item.setGoodsSource(GoodsSourceType.WAREHOUSE);
                item.setInventoryId(orderItem.getBuhuoPojo().getInventoryId());
                orderItemService.save(item);
            });
        }
        ;
        return Result.success();
    }


}




























