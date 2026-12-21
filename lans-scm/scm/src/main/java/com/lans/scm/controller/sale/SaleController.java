package com.lans.scm.controller.sale;

import cn.hutool.core.lang.Pair;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.*;
import com.lans.scm.service.*;
import com.lans.scm.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/sale")
public class SaleController {
    @Autowired
    OrdersSaleService ordersSaleService;
    @Autowired
    OrderItemSaleService orderItemSaleService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    private OrderItemPurchaseService orderItemPurchaseService;
    @Autowired
    private PretaskService pretaskService;
    @Autowired
    private OrdersPurchaseService ordersPurchaseService;
    @Autowired
    private DeptService deptService;
    @Autowired
    OrderItemSaleinvoutService orderItemSaleinvoutService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    CustomerTypeService customerTypeService;
    @Autowired
    private CustomerService customerService;
    @Autowired
    GoodsService goodsService;

    @GetMapping("/list")
    public Result list(int currentPage, int pageSize, LocalDate startDate,
                       LocalDate endDate,String custName,String settleCustName,String custTypeName,
                       String linkman,Long custAreId,Long custAttr,Integer saleType,
                       @RequestParam(required = false) String orderSource ) {
        LocalDate endDate2 = endDate.plusDays(1);//手动增加一天---因为createtime是datetime格式

        LambdaQueryWrapper<OrdersSale> wrapper = new LambdaQueryWrapper<OrdersSale>().eq(OrdersSale::getEnterpriseId, LansTools.getEnterPriseId())
                .between(OrdersSale::getCreateTime, startDate, endDate2);

        LambdaQueryWrapper<OrdersSale> wrapper2 = new LambdaQueryWrapper<OrdersSale>().eq(OrdersSale::getEnterpriseId, LansTools.getEnterPriseId())
                .between(OrdersSale::getCreateTime, startDate, endDate2);

        if (StrUtil.isNotBlank(orderSource)){
            wrapper.eq(OrdersSale::getOrderSource, orderSource.trim());
            wrapper2.eq(OrdersSale::getOrderSource, orderSource.trim());
        }

        if (!StrUtil.isEmptyIfStr(custName)){
            wrapper.like(OrdersSale::getCustomerName,custName);
        }
        if (!StrUtil.isEmptyIfStr(settleCustName)){
            wrapper.like(OrdersSale::getSettleCustomerName,settleCustName);
            wrapper2.like(OrdersSale::getSettleCustomerName,settleCustName);
        }
        if (!StrUtil.isEmptyIfStr(linkman)){
            wrapper.like(OrdersSale::getLinkman,linkman);
            wrapper2.like(OrdersSale::getLinkman,linkman);
        }





        if (!StrUtil.isEmptyIfStr(custTypeName)){
            wrapper.exists("select 1 from customer_type where name LIKE CONCAT('%', {0}, '%') and customer_type.id =  orders_sale.custTypeId",custTypeName);
            wrapper2.exists("select 1 from customer_type where name LIKE CONCAT('%', {0}, '%') and customer_type.id =  orders_sale.custTypeId",custTypeName);
        }
        //客户区局搜索
        if (custAreId !=  null){
            wrapper.exists("select 1 from customer where customer.id = orders_sale.customerId and customer.custAreId = "+custAreId);
            wrapper2.exists("select 1 from customer where customer.id = orders_sale.customerId and customer.custAreId = "+custAreId);

        }
        //客户属性搜索
        if (custAttr != null){
            wrapper.exists("select 1 from customer where customer.id = orders_sale.customerId and customer.custAttr = "+custAttr);
            wrapper2.exists("select 1 from customer where customer.id = orders_sale.customerId and customer.custAttr = "+custAttr);

        }


        //计算每个单据的状态---动态计算
        Page<OrdersSale> page = ordersSaleService.page(new Page<>(currentPage, pageSize), wrapper);
        List<OrdersSale> list_all_order_sales = page.getRecords();

        if (!StrUtil.isEmptyIfStr(custName)){

            list_all_order_sales =   ordersSaleService.listChildCustomerOrdersByOrderSales(list_all_order_sales,wrapper2);
//            List<Integer> list_customerId = list_all_order_sales.stream().map(OrdersSale::getCustomerId).distinct().toList();
//            //依据上下级查询其余订单--递归进行查询
//            ArrayList<Customer> list_all_child_customers = new ArrayList<>();
//            for (Integer customerId : list_customerId) {
//                //查询他的下级的下级
//               List<Customer> list_child_customer =  customerService.queryChildCustomerByParentId(customerId);
//                list_all_child_customers.addAll(list_child_customer);
//
//            }
//            List<Integer> list_all_child_customerIds = list_all_child_customers.stream().map(Customer::getId).distinct().toList();
//            if (!list_all_child_customerIds.isEmpty()){
//                wrapper2.in(OrdersSale::getCustomerId,list_all_child_customerIds);
//                List<OrdersSale> list_all_child_orders = ordersSaleService.list(wrapper2);
//                //需要校验下是否有重复的
//                list_all_order_sales.addAll(list_all_child_orders);
//
//                // 根据 id 去重（保留最后一个出现的对象）
//                list_all_order_sales = list_all_order_sales.stream()
//                        .collect(Collectors.toMap(
//                                OrdersSale::getId,  // 键：id
//                                order -> order,      // 值：对象本身
//                                (existing, replacement) -> replacement // 如果 id 重复，保留后者
//                        ))
//                        .values()
//                        .stream()
//                        .toList();
//            }
        }
//        page.getRecords().forEach(ordersSale -> {
          list_all_order_sales.forEach(ordersSale -> {
            String saleMaterialTypes = MaterialTypes.getSaleMaterialTypes(ordersSale.getMaterialTypes());
            ordersSale.setMaterialTypesStr(saleMaterialTypes);

            //查询客户类别
            CustomerType customerType = customerTypeService.getById(ordersSale.getCustTypeId());
            if (customerType != null){
                ordersSale.setCustTypeName(customerType.getName());
            }
        });
        //按照时间进行排序--倒序
//        list_all_order_sales.sort(Comparator.comparing(OrdersSale::getCreateTime).reversed());
        List<OrdersSale> sortedList = list_all_order_sales.stream()
                .sorted(Comparator.comparing(OrdersSale::getCreateTime).reversed()).toList();
        page.setRecords(sortedList);
        return Result.success(page);
    }

    @PostMapping("/createSaleOrder")
    @Transactional(rollbackFor = Exception.class)
    public Result createSaleOrder(@RequestBody OrdersSale order) {
        int enterPriseId = LansTools.getEnterPriseId();
        //提取单据的属性
        List<Goods> list_goods = order.getList_items_goods();
        String order_material_types = list_goods.stream().
                filter(goods -> !StrUtil.isEmptyIfStr(goods.getMaterialTypes()))
                .flatMap(goods -> Arrays.stream(goods.getMaterialTypes().split(",")))
                .map(String::trim)
                .distinct()
                .collect(Collectors.joining(","));

        order.setMaterialTypes(order_material_types);
        order.setEnterpriseId(enterPriseId);
        //将配件的数量剔除掉
//        BigDecimal count_sale = list_goods.stream().filter(goods -> !goods.getMaterialTypes().contains(MaterialTypes.SALE_ATTACH + ""))
//                .map(Goods::getOrder_count).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
        BigDecimal count_ccp = new BigDecimal("0");
        BigDecimal count_bcp = new BigDecimal("0");
        BigDecimal count_gift = new BigDecimal("0");
//        BigDecimal count_total = new BigDecimal("0");
        //产成品的数量
        for (Goods goods : list_goods) {
            if (goods.getSaleType() == SaleTypes.CCP){
                count_ccp = count_ccp.add(goods.getOrder_count());
            }else if (goods.getSaleType() == SaleTypes.BCP){
                count_bcp = count_bcp.add(goods.getOrder_count());
            }else if (goods.getSaleType() == SaleTypes.GIFT){
                count_gift = count_gift.add(goods.getOrder_count());
            }
//            count_total = count_total.add(goods.getOrder_count()); //count_total--在前端页面就进行了计算--总的条目数--需要总的数量:可以产成品+半成品+配件+赠品
        }





        //查找客户的类别
        Customer customer = customerService.getById(order.getCustomerId());
        Integer custTypeId = customer.getCustTypeId();
//        String  custTypeName = "";
        if (customer.getCustTypeId() != null) {
            CustomerType custType = customerTypeService.getById(customer.getCustTypeId());
//            order.setCustTypeName(custType.getName());
            order.setCustTypeId(custType.getId());
//            custTypeName = custType.getName();
        }


        order.setCount(count_ccp); //产成品数量
        order.setCountBcp(count_bcp);//半成品数量
        order.setCountGift(count_gift);//赠品数量


        ordersSaleService.save(order);

        Integer settleCustomerId = order.getSettleCustomerId();
        String settleCustomerName = order.getSettleCustomerName();
        List<OrderItemSale> list = new ArrayList<>();
        for (Goods goods : order.getList_items_goods()) {
            //创建销售详单
            OrderItemSale item = new OrderItemSale();
            item.setGoodsId(goods.getId());
            item.setGoodsUnit(goods.getUnit_base());
            item.setGoodsSpec(goods.getSpec());
            item.setGoodsName(goods.getName());
            item.setOrderId(order.getId());
            item.setEnterpriseId(enterPriseId);
            item.setSaleType(goods.getSaleType());//销售类型---销售,配件,赠品


            //关联属性--用的是时间戳--pc端生辰的--表示:销售品和配件之间的关系
            item.setTempId(goods.getTempId());
            item.setTempPid(goods.getTempPid());

            //客户类别设置
            item.setCustTypeId(custTypeId);
//            item.setCustTypeName(custTypeName);


            //关键属性
            item.setMaterialTypes(goods.getMaterialTypes());
            item.setOrderCount(goods.getOrder_count());
            item.setPrice(new BigDecimal(goods.getPrice()));
            item.setSn(goods.isSn());
//            item.setItemSum(new BigDecimal(goods.getSum()));
            item.setItemSum(goods.getSum());
            item.setCustomerId(order.getCustomerId());
            item.setCustomerName(order.getCustomerName());
            item.setSettleCustomerId(settleCustomerId); //结算单位--进行同步
            item.setSettleCustomerName(settleCustomerName); //结算单位--进行同步
            item.setDeliveryDate(order.getDeliveryDate());

            if (goods.getMaterialTypes().contains(MaterialTypes.PURCHASE + "")) {
                item.setPurchaseState(OrderSaleState.PURCHASE_INIT);
            } else if (goods.getMaterialTypes().contains(MaterialTypes.PROCESSSELF + "") || goods.getMaterialTypes().contains(MaterialTypes.PROCESSOUT + "")) {
                item.setProcessState(OrderSaleState.PROCESS_INIT);
            }

            if (goods.getPid() != null){
                Goods goods_spu = goodsService.getById(goods.getPid());
                if (goods_spu != null){
                    item.setSpuId(goods_spu.getId());
                    item.setSpuName(goods_spu.getName());
                }
            }

            list.add(item);
        }
        orderItemSaleService.saveBatch(list);
        return Result.success();
    }

    @GetMapping("/deleteById")
    @Transactional(rollbackFor = Exception.class)
    public Result deleteById(long orderId) {
        boolean b = ordersSaleService.removeById(orderId);
        return Result.success();
    }





    @PostMapping("/createZbPurchaseOrderByGoods")
    @Transactional(rollbackFor = Exception.class)
    public Result createZbPurchaseOrderByGoods(@RequestParam("syncGoodsPrice") boolean syncGoodsPrice, @RequestBody OrdersPurchase order) {
        int enterPriseId = LansTools.getEnterPriseId();
        order.setEnterpriseId(enterPriseId);
        order.setType(PurchaseType.order);//类型就是采购订单--已经有供应商了
        order.setFromType(OrderStateUtils.getOrderPurchaseFromType(order));

        ordersPurchaseService.save(order);
        List<OrderItemPurchase> list = new ArrayList<>();
        for (Goods goods : order.getList_items_goods()) {
            //创建销售详单
            OrderItemPurchase item = new OrderItemPurchase();
            item.setGoodsId(goods.getId());
            item.setSpec(goods.getSpec());
            item.setSum(goods.getSum());//金额---不用表达式了
            item.setGoodsName(goods.getName());
            item.setOrderId(order.getId());
            item.setMultiUnit(goods.isMultiUnit());
//
//            item.setDeptId(dept_pszx.getId());
//            item.setDeptName(dept_pszx.getDeptName());
            item.setMaterialTypes(goods.getMaterialTypes());
//            item.setPid(order.getId());

            //关键属性
//            item.setMaterialTypes(goods.getMaterialTypes());

            //多单位问题
            //单位如何进行复位呢
            if (goods.getRatio().compareTo(BigDecimal.ONE) != 0 ){
                BigDecimal count = goods.getOrder_count().multiply(goods.getRatio());
                item.setPurchaseCount(count);
                //设置基础单位
                GoodsUnit unit_base = goods.getList_units().stream().filter(unit -> unit.getType() == GoodsUnitType.BASE.getType()).findFirst().get();
                item.setUnit(unit_base.getBaseUnitName());
                //设置单价---单价应当是进行除的
                BigDecimal base_price = new BigDecimal(goods.getPrice()).divide(goods.getRatio(), 1, RoundingMode.HALF_UP);
                item.setPrice(base_price);
            }else{
                item.setPurchaseCount(goods.getOrder_count());
                item.setUnit(goods.getUnit_base());
                item.setPrice(new BigDecimal(goods.getPrice()));

            }
//            item.setSn(goods.isSn());
//            item.setSum(new BigDecimal(goods.getSum()));//sum是自动生成的--不可设置
            item.setSupplierId(order.getSupplierId());
            item.setSupplierName(order.getSupplierName());
//            item.setPlainTime(order.getPlainTime());
            item.setType(PurchaseType.order);
            list.add(item);

            //更新采购引擎
            if (syncGoodsPrice) {
                boolean b = supplierGoodsService.updateZbSupplierGoods(goods.getId(), order.getSupplierId(), goods.getPrice());
            }
        }
        orderItemPurchaseService.saveBatch(list);
        return Result.success();
    }


    @GetMapping("/getWithItemsById")
    public Result getWithItemsById(long id) {
        OrdersSale ordersSale = ordersSaleService.getById(id);

        List<OrderItemSale> list = orderItemSaleService.lambdaQuery().eq(OrderItemSale::getOrderId, id).list();

        //获取销售单对应的--序列号----已经出库了,并且是序列的
        List<OrderItemSale> list_sn_out = list.stream().filter(item -> item.isSn() && item.getOutInvTotalCount().compareTo(BigDecimal.ZERO) > 0).toList();
        for (OrderItemSale itemSale : list_sn_out) {
            List<OrderItemSaleOut> list_out = orderItemSaleinvoutService.lambdaQuery().eq(OrderItemSaleOut::getSaleItemId, itemSale.getId()).list();
            List<String> list_serical_codes = new ArrayList<>();
            for (OrderItemSaleOut itemOut : list_out) {
                if (StrUtil.isEmptyIfStr(itemOut.getSerialCodes())) {
                    continue;
                }
                //剔除已退货的序列号---原serialCodes保持不变
                Set<String> returned_codes = new HashSet<>();
                if (StrUtil.isNotEmpty(itemOut.getReturnSerialCodes())) {
                    for (String code : itemOut.getReturnSerialCodes().split(",")) {
                        if (StrUtil.isNotEmpty(code.trim())) {
                            returned_codes.add(code.trim());
                        }
                    }
                }
                for (String code : itemOut.getSerialCodes().split(",")) {
                    String serialCode = code.trim();
                    if (StrUtil.isNotEmpty(serialCode) && !returned_codes.contains(serialCode)) {
                        list_serical_codes.add(serialCode);
                    }
                }
            }
            itemSale.setList_serial_product_codes(list_serical_codes);
        }

        ordersSale.setList_items(list);
        return Result.success(ordersSale);
    }

    @GetMapping("/getMergeOrderItems")
    public Result getMergeOrderItems(String orderSaleIds) {
        String[] split = orderSaleIds.split(",");
        List<OrderItemSale> list = orderItemSaleService.lambdaQuery()
                .in(OrderItemSale::getOrderId, Arrays.asList(split)).list();
        Map<Integer, List<OrderItemSale>> map_goodsId_list = list.stream().collect(Collectors.groupingBy(OrderItemSale::getGoodsId));
        List<OrderItemSale> list_result = new ArrayList<>();


        for (List<OrderItemSale> list_goods : map_goodsId_list.values()) {
            OrderItemSale orderItemSale = list_goods.get(0);

            if (orderItemSale.getMaterialTypes().contains(MaterialTypes.SALE_ATTACH + "")){
                continue;//配件剔除
            }
            BigDecimal toal_order_count = new BigDecimal("0");
            BigDecimal toal_order_outinv_count = new BigDecimal("0");
            BigDecimal total_sum = new BigDecimal("0");
            for (OrderItemSale item : list_goods) {
                toal_order_count = toal_order_count.add(item.getOrderCount());
                toal_order_outinv_count = toal_order_outinv_count.add(item.getOutInvTotalCount());
                total_sum= total_sum.add(item.getItemSum());

            }
            orderItemSale.setOrderCount(toal_order_count);
            orderItemSale.setItemSum(total_sum);
            orderItemSale.setOutInvTotalCount(toal_order_outinv_count);
            //计算客户数或者门店数----各算各的
            long count_customer = list_goods.stream().map(OrderItemSale::getCustomerName).distinct().count();

            orderItemSale.setCustomerCount(count_customer);

            list_result.add(orderItemSale);
        }
        return Result.success(list_result);
    }


    @GetMapping("/getMergeCustomerItems")
    public Result getMergeCustomerItems(String orderSaleIds, int goodsId) {
        String[] split = orderSaleIds.split(",");
        List<OrderItemSale> list = orderItemSaleService.lambdaQuery().in(OrderItemSale::getOrderId, Arrays.asList(split)).eq(OrderItemSale::getGoodsId, goodsId).list();
        Map<String, List<OrderItemSale>> map_customer_list = list.stream().collect(Collectors.groupingBy(OrderItemSale::getCustomerName));
        ArrayList<OrderItemSale> list_result = new ArrayList<>();
        for (List<OrderItemSale> list_customer : map_customer_list.values()) {
            OrderItemSale orderItemSale_first = list_customer.get(0);
            //计算总量,总出库量
            BigDecimal toal_order_count = new BigDecimal("0");
            BigDecimal toal_order_outinv_count = new BigDecimal("0");
            for (OrderItemSale item : list_customer) {
                toal_order_count = toal_order_count.add(item.getOrderCount());
                toal_order_outinv_count = toal_order_outinv_count.add(item.getOutInvTotalCount());
            }
            orderItemSale_first.setOrderCount(toal_order_count);
            orderItemSale_first.setOutInvTotalCount(toal_order_outinv_count);
            list_result.add(orderItemSale_first);
        }
        return Result.success(list_result);
    }


    @GetMapping("/listoutorder")
    public Result listoutorder(@RequestParam(value = "startTime", required = false) LocalDate startTime, @RequestParam(value = "endTime", required = false) LocalDate endTime) {
        int enterPriseId = LansTools.getEnterPriseId();

        LambdaQueryWrapper<OrdersSale> queryWrapper = new LambdaQueryWrapper<OrdersSale>()
                .eq(OrdersSale::getEnterpriseId, enterPriseId)
                .eq(OrdersSale::isAllToChuku,false);//没有都出库的就可以过来
//                .isNull(OrdersSale::getSaleMrpId);//没有进行mrp计算的---可以进行选单
        if (startTime != null && endTime != null) {
            LocalDate endTime2 = endTime.plusDays(1);
            queryWrapper.between(OrdersSale::getCreateTime, startTime, endTime2);
        }

        List<OrdersSale> list_orders = ordersSaleService.list(queryWrapper);
        return Result.success(list_orders);
    }

    @GetMapping("/getItemsByOrderIds")
    public Result getItemsByOrderIds(String orderIds) {
        if (!StrUtil.isEmptyIfStr(orderIds)) {
            List<OrderItemSale> list = orderItemSaleService.lambdaQuery().inSql(OrderItemSale::getOrderId, orderIds).list();
            //需要知道哪个仓库
            //这里没有说是哪个仓库
            for (OrderItemSale item : list) {
                List<Inventory> list_inventorys = inventoryService.lambdaQuery().exists("select 1 from  inventory_items where inventory_items.goodsId =" + item.getGoodsId() + " and inventory_items.inventoryId = inventory.id").list();
                if (!list_inventorys.isEmpty()) {
                    Inventory inventory = list_inventorys.get(0);
                    item.setInventoryId(inventory.getId());
                    item.setInventoryName(inventory.getInventoryName());
                }
            }
            return Result.success(list);
        } else {
            return Result.error("单据ID不可为空");
        }

    }
    @GetMapping("/getByIds")
    public Result getByIds(String orderIds){
        List<OrdersSale> list = ordersSaleService.lambdaQuery().inSql(OrdersSale::getId, orderIds).list();
        //获取详单
        ArrayList<OrderItemSale> list_result = new ArrayList<>();
        for (OrdersSale order : list) {
            List<OrderItemSale> list_items = orderItemSaleService.lambdaQuery().eq(OrderItemSale::getOrderId, order.getId()).list();
            List<OrderItemSale> list_items_sale = list_items.stream().filter(item -> item.getMaterialTypes().contains(MaterialTypes.SALE + "")).toList();
            for (OrderItemSale item : list_items_sale) {
                item.setLinkman(order.getLinkman());
                item.setAddress(order.getCustomerAddress());
                item.setMobile(order.getLinkphone());
                item.setCreateTimeStr(DateUtils.date2string5(order.getCreateTime()));
            }
            list_result.addAll(list_items_sale);
        }

        //依据时间倒序排序
        list_result.sort(Comparator.comparing(OrderItemSale::getCreateTime).reversed());
        return Result.success(list_result);
    }

    /**
     * 依据销售订单id集合(英文逗号分隔)查询销售订单列表
     */
    @GetMapping("/getOrdersByIds")
    public Result getOrdersByIds(String orderSaleIds) {
        if (StrUtil.isEmptyIfStr(orderSaleIds)) {
            return Result.error("销售订单ID不可为空");
        }
        List<Long> list_ids = Arrays.stream(orderSaleIds.split(","))
                .filter(id -> !StrUtil.isEmptyIfStr(id.trim()))
                .map(id -> Long.valueOf(id.trim()))
                .toList();
        List<OrdersSale> list = ordersSaleService.lambdaQuery()
                .eq(OrdersSale::getEnterpriseId, LansTools.getEnterPriseId())
                .in(OrdersSale::getId, list_ids)
                .list();
        return Result.success(list);
    }
}

































