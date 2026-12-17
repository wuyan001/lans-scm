package com.lans.scm.controller.sale;

import cn.hutool.core.util.StrUtil;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.OrderExecuteState;
import com.lans.scm.common.SaleTypes;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 销售退货
 * 说明:
 * 1.一个销售订单可以对应多张退货单
 * 2.可退数量 = 销售详单的累计出库量 - 累计已退货数量
 * 3.本次所有接口都在此controller中,不改动原有销售相关接口
 */
@RestController
@RequestMapping("/saleReturn")
public class OrderSaleReturnController {
    @Autowired
    OrdersSaleService ordersSaleService;
    @Autowired
    OrderItemSaleService orderItemSaleService;
    @Autowired
    OrderItemSaleinvoutService orderItemSaleinvoutService;
    @Autowired
    OrdersSaleOutinvService ordersSaleOutinvService;
    @Autowired
    OrdersSaleReturnService ordersSaleReturnService;
    @Autowired
    OrderItemSaleReturnService orderItemSaleReturnService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    InventoryFlowService inventoryFlowService;
    @Autowired
    TaskSerialProductService taskSerialProductService;
    @Autowired
    DeptService deptService;

    /**
     * 校验销售订单中是否还有可以退货的货品---返回可退货的明细条数
     */
    @GetMapping("/checkReturnable")
    public Result checkReturnable(long orderSaleId) {
        OrdersSale order = getSaleOrder(orderSaleId);
        if (order == null) {
            return Result.error("销售订单不存在");
        }
        if (!isOutFinished(order)) {
            return Result.error("该销售订单尚未完成出库,不能退货");
        }
        List<OrderItemSale> list_items = orderItemSaleService.lambdaQuery()
                .eq(OrderItemSale::getOrderId, orderSaleId).list();
        long count = list_items.stream().filter(item -> getReturnableCount(item).compareTo(BigDecimal.ZERO) > 0).count();
        return Result.success(count);
    }

    /**
     * 销售订单是否已完成出库---只有完成出库的订单才允许退货(退货时库存才需要增加并写流水)
     */
    private boolean isOutFinished(OrdersSale order) {
        return order.isAllToChuku() || Objects.equals(order.getExecuteState(), OrderExecuteState.executed);
    }

    /**
     * 退货页面数据---销售订单信息 + 明细(含可退数量与可退序列号)
     */
    @GetMapping("/getReturnPageData")
    public Result getReturnPageData(long orderSaleId) {
        OrdersSale order = getSaleOrder(orderSaleId);
        if (order == null) {
            return Result.error("销售订单不存在");
        }
        if (!isOutFinished(order)) {
            return Result.error("该销售订单尚未完成出库,不能退货");
        }
        List<OrderItemSale> list_items = orderItemSaleService.lambdaQuery()
                .eq(OrderItemSale::getOrderId, orderSaleId).list();
        for (OrderItemSale item : list_items) {
            item.setReturnableCount(getReturnableCount(item));
            //序列号
            if (item.isSn() && item.getReturnableCount().compareTo(BigDecimal.ZERO) > 0) {
                List<Long> list_serial_ids = getReturnableSerialIds(item.getId());
                if (!list_serial_ids.isEmpty()) {
                    item.setList_returnable_serials(taskSerialProductService.lambdaQuery()
                            .in(TaskSerialProduct::getId, list_serial_ids)
                            .orderByAsc(TaskSerialProduct::getSerialCode)
                            .list());
                }
            }
        }
        order.setList_items(list_items);
        return Result.success(order);
    }

    /**
     * 入库仓库---配送中心与加工中心的仓库
     */
    @GetMapping("/listInventories")
    public Result listInventories() {
        int enterpriseId = LansTools.getEnterPriseId();
        List<Integer> list_dept_ids = deptService.getDeptIdsByTypes(enterpriseId, DeptType.PSZX, DeptType.ProcessingCenter);
        if (list_dept_ids == null || list_dept_ids.isEmpty()) {
            return Result.success(new ArrayList<Inventory>());
        }
        List<Inventory> list = inventoryService.lambdaQuery()
                .in(Inventory::getDeptId, list_dept_ids)
                .orderByAsc(Inventory::getId)
                .list();
        return Result.success(list);
    }

    /**
     * 某个销售订单的退货单列表
     */
    @GetMapping("/listByOrderSaleId")
    public Result listByOrderSaleId(long orderSaleId) {
        List<OrdersSaleReturn> list = ordersSaleReturnService.lambdaQuery()
                .eq(OrdersSaleReturn::getOrderSaleId, orderSaleId)
                .eq(OrdersSaleReturn::getEnterpriseId, LansTools.getEnterPriseId())
                .orderByDesc(OrdersSaleReturn::getCreateTime)
                .list();
        return Result.success(list);
    }

    /**
     * 退货单详情
     */
    @GetMapping("/getReturnDetailById")
    public Result getReturnDetailById(long returnId) {
        OrdersSaleReturn order = ordersSaleReturnService.getById(returnId);
        if (order == null || !Objects.equals(order.getEnterpriseId(), LansTools.getEnterPriseId())) {
            return Result.error("退货单不存在");
        }
        List<OrderItemSaleReturn> list_items = orderItemSaleReturnService.lambdaQuery()
                .eq(OrderItemSaleReturn::getOrderId, returnId).list();
        for (OrderItemSaleReturn item : list_items) {
            if (!StrUtil.isEmptyIfStr(item.getSerialCodeIds())) {
                List<Long> list_serial_ids = parseIds(item.getSerialCodeIds());
                if (!list_serial_ids.isEmpty()) {
                    item.setList_serial_products(taskSerialProductService.listByIds(list_serial_ids));
                }
            }
        }
        order.setList_items(list_items);
        order.setSaleOrder(ordersSaleService.getById(order.getOrderSaleId()));
        return Result.success(order);
    }

    /**
     * 提交退货---入库并写库存流水
     */
    @PostMapping("/submit")
    @Transactional(rollbackFor = Exception.class)
    public Result submit(@RequestBody OrdersSaleReturn returnOrder) {
        int enterpriseId = LansTools.getEnterPriseId();
        if (returnOrder.getOrderSaleId() == null) {
            return Result.error("请选择销售订单");
        }
        OrdersSale order = getSaleOrder(returnOrder.getOrderSaleId());
        if (order == null) {
            return Result.error("销售订单不存在");
        }
        //必须是已完成出库的销售订单才允许退货---退货时库存才需要增加并写流水
        if (!isOutFinished(order)) {
            return Result.error("该销售订单尚未完成出库,不能退货");
        }
        if (StrUtil.isEmptyIfStr(returnOrder.getReason())) {
            return Result.error("请填写退货原因");
        }
        if (returnOrder.getInventoryId() == null) {
            return Result.error("请选择入库仓库");
        }
        Inventory inventory = inventoryService.getById(returnOrder.getInventoryId());
        if (inventory == null || inventory.getEnterpriseId() != enterpriseId) {
            return Result.error("入库仓库不存在");
        }
        List<OrderItemSaleReturn> list_submit = returnOrder.getList_items();
        if (list_submit == null || list_submit.isEmpty()) {
            return Result.error("请选择需要退货的货品");
        }

        List<OrderItemSale> list_sale_items = orderItemSaleService.lambdaQuery()
                .eq(OrderItemSale::getOrderId, order.getId()).list();
        Map<Long, OrderItemSale> map_sale_items = list_sale_items.stream()
                .collect(Collectors.toMap(OrderItemSale::getId, item -> item));

        //===== 第一遍:全量校验---此阶段不写库 =====
        Map<Long, BigDecimal> map_submit_counts = new HashMap<>();
        Map<Long, List<Long>> map_submit_serials = new HashMap<>();
        for (OrderItemSaleReturn item : list_submit) {
            if (item.getSaleItemId() == null) {
                return Result.error("退货货品不能为空");
            }
            OrderItemSale saleItem = map_sale_items.get(item.getSaleItemId());
            if (saleItem == null) {
                return Result.error("退货货品不属于该销售订单");
            }
            if (item.getCount() == null || item.getCount().compareTo(BigDecimal.ZERO) <= 0) {
                return Result.error("[" + saleItem.getGoodsName() + "]退货数量必须大于0");
            }
            BigDecimal old_submit = map_submit_counts.getOrDefault(saleItem.getId(), BigDecimal.ZERO);
            BigDecimal curr_submit = old_submit.add(item.getCount());
            map_submit_counts.put(saleItem.getId(), curr_submit);

            BigDecimal returnable = getReturnableCount(saleItem);
            if (curr_submit.compareTo(returnable) > 0) {
                return Result.error("[" + saleItem.getGoodsName() + "]退货数量超过可退数量(" + returnable.stripTrailingZeros().toPlainString() + ")");
            }
            //序列号校验
            if (saleItem.isSn()) {
                List<Long> list_ids = item.getList_serial_product_ids();
                if (list_ids == null || list_ids.isEmpty()) {
                    return Result.error("[" + saleItem.getGoodsName() + "]请选择退货的序列号");
                }
                List<Long> list_all_ids = map_submit_serials.getOrDefault(saleItem.getId(), new ArrayList<>());
                list_all_ids.addAll(list_ids);
                if (list_all_ids.size() != list_all_ids.stream().distinct().count()) {
                    return Result.error("[" + saleItem.getGoodsName() + "]序列号重复");
                }
                if (new BigDecimal(list_all_ids.size()).compareTo(curr_submit) != 0) {
                    return Result.error("[" + saleItem.getGoodsName() + "]序列号数量与退货数量不一致");
                }
                List<Long> list_can_return = getReturnableSerialIds(saleItem.getId());
                if (!list_can_return.containsAll(list_all_ids)) {
                    return Result.error("[" + saleItem.getGoodsName() + "]所选序列号不在可退范围内");
                }
                map_submit_serials.put(saleItem.getId(), list_all_ids);
            }
        }

        //===== 第二遍:统一写库 =====
        //1.退货单
        OrdersSaleReturn order_return = new OrdersSaleReturn();
        order_return.setCode("RT" + DateUtils.get_hms() + order.getId());
        order_return.setOrderSaleId(order.getId());
        order_return.setOrderSaleCode(order.getCode());
        order_return.setCustomerId(order.getCustomerId());
        order_return.setCustomerName(order.getCustomerName());
        order_return.setLinkman(order.getLinkman());
        order_return.setLinkphone(order.getLinkphone());
        order_return.setCustomerAddress(order.getCustomerAddress());
        order_return.setInventoryId(inventory.getId());
        order_return.setInventoryName(inventory.getInventoryName());
        order_return.setReason(returnOrder.getReason());
        order_return.setCount(BigDecimal.ZERO);
        order_return.setTotalCount(BigDecimal.ZERO);
        order_return.setSum(BigDecimal.ZERO);
        order_return.setEnterpriseId(enterpriseId);
        ordersSaleReturnService.save(order_return);

        BigDecimal total_count = BigDecimal.ZERO;
        BigDecimal total_sum = BigDecimal.ZERO;
        //订单头上的退货数量只统计产成品---与createSaleOrder中count_ccp口径保持一致
        BigDecimal total_count_ccp = BigDecimal.ZERO;
        for (OrderItemSaleReturn item : list_submit) {
            OrderItemSale saleItem = map_sale_items.get(item.getSaleItemId());
            BigDecimal price = saleItem.getPrice() == null ? BigDecimal.ZERO : saleItem.getPrice();
            BigDecimal item_sum = price.multiply(item.getCount()).setScale(2, RoundingMode.HALF_UP);

            //2.退货详单
            OrderItemSaleReturn item_return = new OrderItemSaleReturn();
            item_return.setOrderId(order_return.getId());
            item_return.setSaleOrderId(order.getId());
            item_return.setSaleItemId(saleItem.getId());
            item_return.setGoodsId(saleItem.getGoodsId());
            item_return.setGoodsName(saleItem.getGoodsName());
            item_return.setGoodsSpec(saleItem.getGoodsSpec());
            item_return.setGoodsUnit(saleItem.getGoodsUnit());
            item_return.setSaleType(saleItem.getSaleType());
            item_return.setPrice(price);
            item_return.setCount(item.getCount());
            item_return.setSum(item_sum);
            item_return.setPs(item.getPs());
            item_return.setSn(saleItem.isSn());
            item_return.setInventoryId(inventory.getId());
            item_return.setInventoryName(inventory.getInventoryName());
            item_return.setEnterpriseId(enterpriseId);
            //序列号
            if (saleItem.isSn() && item.getList_serial_product_ids() != null && !item.getList_serial_product_ids().isEmpty()) {
                List<Long> list_ids = item.getList_serial_product_ids();
                item_return.setSerialCodeIds(list_ids.stream().map(String::valueOf).collect(Collectors.joining(",")));
                item_return.setSerialCodes(taskSerialProductService.listByIds(list_ids).stream()
                        .map(TaskSerialProduct::getSerialCode).collect(Collectors.joining(",")));
            }
            orderItemSaleReturnService.save(item_return);

            total_count = total_count.add(item.getCount());
            total_sum = total_sum.add(item_sum);
            //订单头的退货数量只累加产成品(CCP)
            if (saleItem.getSaleType() != null && saleItem.getSaleType() == SaleTypes.CCP) {
                total_count_ccp = total_count_ccp.add(item.getCount());
            }

            //3.库存入库 + 写流水
            saveReturnInventoryAndFlow(enterpriseId, order_return, item_return, inventory);

            //4.销售详单回写累计退货数量
            BigDecimal saleItem_returnCount = (saleItem.getReturnCount() == null ? BigDecimal.ZERO : saleItem.getReturnCount())
                    .add(item.getCount());
            orderItemSaleService.lambdaUpdate()
                    .set(OrderItemSale::getReturnCount, saleItem_returnCount)
                    .eq(OrderItemSale::getId, saleItem.getId())
                    .update();
            saleItem.setReturnCount(saleItem_returnCount);

            //5.序列号恢复可用---并改挂到本次入库的仓库
            restoreReturnSerials(item_return, inventory);
            //6.销售出库详单记录退货的序列号---原serialCodes/serialCodeIds保持不变
            appendReturnSerialsToOutItems(item_return);
        }

        //6.回写退货单合计---count只统计产成品,totalCount为全部明细合计,sum为全量金额
        ordersSaleReturnService.lambdaUpdate()
                .set(OrdersSaleReturn::getCount, total_count_ccp)
                .set(OrdersSaleReturn::getTotalCount, total_count)
                .set(OrdersSaleReturn::getSum, total_sum)
                .eq(OrdersSaleReturn::getId, order_return.getId())
                .update();

        //7.销售订单回写累计退货数量---只统计产成品,与订单上的count口径一致
        BigDecimal order_returnCount = (order.getReturnCount() == null ? BigDecimal.ZERO : order.getReturnCount())
                .add(total_count_ccp);
        ordersSaleService.lambdaUpdate()
                .set(OrdersSale::getReturnCount, order_returnCount)
                .eq(OrdersSale::getId, order.getId())
                .update();

        return Result.success(order_return.getId());
    }

    /**
     * 获取当前企业下的销售订单
     */
    private OrdersSale getSaleOrder(long orderSaleId) {
        OrdersSale order = ordersSaleService.getById(orderSaleId);
        if (order == null || !Objects.equals(order.getEnterpriseId(), LansTools.getEnterPriseId())) {
            return null;
        }
        return order;
    }

    /**
     * 可退数量 = 累计出库量 - 累计已退货数量
     */
    private BigDecimal getReturnableCount(OrderItemSale item) {
        BigDecimal outInvTotalCount = item.getOutInvTotalCount() == null ? BigDecimal.ZERO : item.getOutInvTotalCount();
        BigDecimal returnCount = item.getReturnCount() == null ? BigDecimal.ZERO : item.getReturnCount();
        BigDecimal returnable = outInvTotalCount.subtract(returnCount);
        return returnable.compareTo(BigDecimal.ZERO) > 0 ? returnable : BigDecimal.ZERO;
    }

    /**
     * 可退的序列号id = 该销售明细所有出库序列号 - 已退货的序列号
     */
    private List<Long> getReturnableSerialIds(Long saleItemId) {
        Set<Long> ids = new LinkedHashSet<>();
        List<OrderItemSaleOut> list_out = orderItemSaleinvoutService.lambdaQuery()
                .eq(OrderItemSaleOut::getSaleItemId, saleItemId).list();
        for (OrderItemSaleOut itemOut : list_out) {
            if (!StrUtil.isEmptyIfStr(itemOut.getSerialCodeIds())) {
                ids.addAll(parseIds(itemOut.getSerialCodeIds()));
            }
        }
        if (ids.isEmpty()) {
            return new ArrayList<>();
        }
        List<OrderItemSaleReturn> list_returned = orderItemSaleReturnService.lambdaQuery()
                .eq(OrderItemSaleReturn::getSaleItemId, saleItemId).list();
        for (OrderItemSaleReturn itemReturn : list_returned) {
            if (!StrUtil.isEmptyIfStr(itemReturn.getSerialCodeIds())) {
                ids.removeAll(parseIds(itemReturn.getSerialCodeIds()));
            }
        }
        return new ArrayList<>(ids);
    }

    /**
     * 校验销售出库单中是否还有可以退货的货品---返回可退货的明细条数
     */
    @GetMapping("/checkReturnableByOut")
    public Result checkReturnableByOut(long orderOutinvId) {
        OrdersSaleOutinv outOrder = getSaleOutOrder(orderOutinvId);
        if (outOrder == null) {
            return Result.error("销售出库单不存在");
        }
        List<OrderItemSaleOut> list_items = orderItemSaleinvoutService.lambdaQuery()
                .eq(OrderItemSaleOut::getOrderId, orderOutinvId).list();
        long count = list_items.stream().filter(item -> getOutReturnableCount(item).compareTo(BigDecimal.ZERO) > 0).count();
        return Result.success(count);
    }

    /**
     * 出库单退货页面数据---销售出库单信息 + 销售订单信息 + 出库明细(含可退数量与可退序列号)
     */
    @GetMapping("/getReturnPageDataByOut")
    public Result getReturnPageDataByOut(long orderOutinvId) {
        OrdersSaleOutinv outOrder = getSaleOutOrder(orderOutinvId);
        if (outOrder == null) {
            return Result.error("销售出库单不存在");
        }
        if (outOrder.getOrderSaleId() == null) {
            return Result.error("该销售出库单未关联销售订单");
        }
        OrdersSale saleOrder = getSaleOrder(outOrder.getOrderSaleId());
        if (saleOrder == null) {
            return Result.error("销售订单不存在");
        }
        List<OrderItemSaleOut> list_items = orderItemSaleinvoutService.lambdaQuery()
                .eq(OrderItemSaleOut::getOrderId, orderOutinvId).list();
        for (OrderItemSaleOut item : list_items) {
            //单价与订单退货口径一致---取销售详单上的价格
            OrderItemSale saleItem = orderItemSaleService.getById(item.getSaleItemId());
            if (saleItem != null) {
                item.setPrice(saleItem.getPrice());
            }
            item.setReturnableCount(getOutReturnableCount(item));
            //序列号
            if (item.isSn() && item.getReturnableCount().compareTo(BigDecimal.ZERO) > 0) {
                List<Long> list_serial_ids = getOutReturnableSerialIds(item);
                if (!list_serial_ids.isEmpty()) {
                    item.setList_returnable_serials(taskSerialProductService.lambdaQuery()
                            .in(TaskSerialProduct::getId, list_serial_ids)
                            .orderByAsc(TaskSerialProduct::getSerialCode)
                            .list());
                }
            }
        }
        Map<String, Object> data = new HashMap<>();
        data.put("outOrder", outOrder);
        data.put("saleOrder", saleOrder);
        data.put("list_items", list_items);
        return Result.success(data);
    }

    /**
     * 提交退货(销售出库单)---入库并写库存流水
     */
    @PostMapping("/submitByOut")
    @Transactional(rollbackFor = Exception.class)
    public Result submitByOut(@RequestBody OrdersSaleReturn returnOrder) {
        int enterpriseId = LansTools.getEnterPriseId();
        if (returnOrder.getOrderoutinvId() == null) {
            return Result.error("请选择销售出库单");
        }
        OrdersSaleOutinv outOrder = getSaleOutOrder(returnOrder.getOrderoutinvId());
        if (outOrder == null) {
            return Result.error("销售出库单不存在");
        }
        if (outOrder.getOrderSaleId() == null) {
            return Result.error("该销售出库单未关联销售订单");
        }
        OrdersSale order = getSaleOrder(outOrder.getOrderSaleId());
        if (order == null) {
            return Result.error("销售订单不存在");
        }
        if (StrUtil.isEmptyIfStr(returnOrder.getReason())) {
            return Result.error("请填写退货原因");
        }
        if (returnOrder.getInventoryId() == null) {
            return Result.error("请选择入库仓库");
        }
        Inventory inventory = inventoryService.getById(returnOrder.getInventoryId());
        if (inventory == null || inventory.getEnterpriseId() != enterpriseId) {
            return Result.error("入库仓库不存在");
        }
        List<OrderItemSaleReturn> list_submit = returnOrder.getList_items();
        if (list_submit == null || list_submit.isEmpty()) {
            return Result.error("请选择需要退货的货品");
        }

        List<OrderItemSaleOut> list_out_items = orderItemSaleinvoutService.lambdaQuery()
                .eq(OrderItemSaleOut::getOrderId, outOrder.getId()).list();
        Map<Long, OrderItemSaleOut> map_out_items = list_out_items.stream()
                .collect(Collectors.toMap(OrderItemSaleOut::getId, item -> item));
        List<OrderItemSale> list_sale_items = orderItemSaleService.lambdaQuery()
                .eq(OrderItemSale::getOrderId, order.getId()).list();
        Map<Long, OrderItemSale> map_sale_items = list_sale_items.stream()
                .collect(Collectors.toMap(OrderItemSale::getId, item -> item));

        //===== 第一遍:全量校验---此阶段不写库 =====
        Map<Long, BigDecimal> map_submit_counts = new HashMap<>();
        Map<Long, List<Long>> map_submit_serials = new HashMap<>();
        Map<Long, BigDecimal> map_sale_submit_counts = new HashMap<>();
        for (OrderItemSaleReturn item : list_submit) {
            if (item.getSaleOutItemId() == null) {
                return Result.error("退货货品不能为空");
            }
            OrderItemSaleOut outItem = map_out_items.get(item.getSaleOutItemId());
            if (outItem == null) {
                return Result.error("退货货品不属于该销售出库单");
            }
            OrderItemSale saleItem = map_sale_items.get(outItem.getSaleItemId());
            if (saleItem == null) {
                return Result.error("退货货品不属于该销售订单");
            }
            if (item.getCount() == null || item.getCount().compareTo(BigDecimal.ZERO) <= 0) {
                return Result.error("[" + saleItem.getGoodsName() + "]退货数量必须大于0");
            }
            //同一出库详单本次累计提交数量校验
            BigDecimal old_submit = map_submit_counts.getOrDefault(outItem.getId(), BigDecimal.ZERO);
            BigDecimal curr_submit = old_submit.add(item.getCount());
            map_submit_counts.put(outItem.getId(), curr_submit);
            BigDecimal out_returnable = getOutItemMaxReturnable(outItem);
            if (curr_submit.compareTo(out_returnable) > 0) {
                return Result.error("[" + saleItem.getGoodsName() + "]退货数量超过可退数量(" + out_returnable.stripTrailingZeros().toPlainString() + ")");
            }
            //再校验销售详单的累计可退数量---与销售订单退货入口共用
            BigDecimal old_sale_submit = map_sale_submit_counts.getOrDefault(saleItem.getId(), BigDecimal.ZERO);
            BigDecimal curr_sale_submit = old_sale_submit.add(item.getCount());
            map_sale_submit_counts.put(saleItem.getId(), curr_sale_submit);
            BigDecimal sale_returnable = getReturnableCount(saleItem);
            if (curr_sale_submit.compareTo(sale_returnable) > 0) {
                return Result.error("[" + saleItem.getGoodsName() + "]退货数量超过可退数量(" + sale_returnable.stripTrailingZeros().toPlainString() + ")");
            }
            //序列号校验
            if (saleItem.isSn()) {
                List<Long> list_ids = item.getList_serial_product_ids();
                if (list_ids == null || list_ids.isEmpty()) {
                    return Result.error("[" + saleItem.getGoodsName() + "]请选择退货的序列号");
                }
                List<Long> list_all_ids = map_submit_serials.getOrDefault(outItem.getId(), new ArrayList<>());
                list_all_ids.addAll(list_ids);
                if (list_all_ids.size() != list_all_ids.stream().distinct().count()) {
                    return Result.error("[" + saleItem.getGoodsName() + "]序列号重复");
                }
                if (new BigDecimal(list_all_ids.size()).compareTo(curr_submit) != 0) {
                    return Result.error("[" + saleItem.getGoodsName() + "]序列号数量与退货数量不一致");
                }
                List<Long> list_can_return = getOutReturnableSerialIds(outItem);
                if (!list_can_return.containsAll(list_all_ids)) {
                    return Result.error("[" + saleItem.getGoodsName() + "]所选序列号不在可退范围内");
                }
                map_submit_serials.put(outItem.getId(), list_all_ids);
            }
        }

        //===== 第二遍:统一写库 =====
        //1.退货单
        OrdersSaleReturn order_return = new OrdersSaleReturn();
        order_return.setCode("RT" + DateUtils.get_hms() + outOrder.getId());
        order_return.setOrderSaleId(order.getId());
        order_return.setOrderSaleCode(order.getCode());
        order_return.setOrderoutinvId(outOrder.getId());
        order_return.setCustomerId(order.getCustomerId());
        order_return.setCustomerName(order.getCustomerName());
        order_return.setLinkman(order.getLinkman());
        order_return.setLinkphone(order.getLinkphone());
        order_return.setCustomerAddress(order.getCustomerAddress());
        order_return.setInventoryId(inventory.getId());
        order_return.setInventoryName(inventory.getInventoryName());
        order_return.setReason(returnOrder.getReason());
        order_return.setCount(BigDecimal.ZERO);
        order_return.setTotalCount(BigDecimal.ZERO);
        order_return.setSum(BigDecimal.ZERO);
        order_return.setEnterpriseId(enterpriseId);
        ordersSaleReturnService.save(order_return);

        BigDecimal total_count = BigDecimal.ZERO;
        BigDecimal total_sum = BigDecimal.ZERO;
        //单头上的退货数量只统计产成品---与销售订单/销售出库单口径保持一致
        BigDecimal total_count_ccp = BigDecimal.ZERO;
        for (OrderItemSaleReturn item : list_submit) {
            OrderItemSaleOut outItem = map_out_items.get(item.getSaleOutItemId());
            OrderItemSale saleItem = map_sale_items.get(outItem.getSaleItemId());
            BigDecimal price = saleItem.getPrice() == null ? BigDecimal.ZERO : saleItem.getPrice();
            BigDecimal item_sum = price.multiply(item.getCount()).setScale(2, RoundingMode.HALF_UP);

            //2.退货详单
            OrderItemSaleReturn item_return = new OrderItemSaleReturn();
            item_return.setOrderId(order_return.getId());
            item_return.setSaleOrderId(order.getId());
            item_return.setSaleItemId(saleItem.getId());
            item_return.setSaleOutItemId(outItem.getId());
            item_return.setGoodsId(saleItem.getGoodsId());
            item_return.setGoodsName(saleItem.getGoodsName());
            item_return.setGoodsSpec(saleItem.getGoodsSpec());
            item_return.setGoodsUnit(saleItem.getGoodsUnit());
            item_return.setSaleType(saleItem.getSaleType());
            item_return.setPrice(price);
            item_return.setCount(item.getCount());
            item_return.setSum(item_sum);
            item_return.setPs(item.getPs());
            item_return.setSn(saleItem.isSn());
            item_return.setInventoryId(inventory.getId());
            item_return.setInventoryName(inventory.getInventoryName());
            item_return.setEnterpriseId(enterpriseId);
            //序列号
            if (saleItem.isSn() && item.getList_serial_product_ids() != null && !item.getList_serial_product_ids().isEmpty()) {
                List<Long> list_ids = item.getList_serial_product_ids();
                item_return.setSerialCodeIds(list_ids.stream().map(String::valueOf).collect(Collectors.joining(",")));
                item_return.setSerialCodes(taskSerialProductService.listByIds(list_ids).stream()
                        .map(TaskSerialProduct::getSerialCode).collect(Collectors.joining(",")));
            }
            orderItemSaleReturnService.save(item_return);

            total_count = total_count.add(item.getCount());
            total_sum = total_sum.add(item_sum);
            //单头上的退货数量只累加产成品(CCP)
            if (saleItem.getSaleType() != null && saleItem.getSaleType() == SaleTypes.CCP) {
                total_count_ccp = total_count_ccp.add(item.getCount());
            }

            //3.库存入库 + 写流水
            saveReturnInventoryAndFlow(enterpriseId, order_return, item_return, inventory);

            //4.销售出库详单回写累计退货数量
            BigDecimal outItem_returnCount = (outItem.getReturnCount() == null ? BigDecimal.ZERO : outItem.getReturnCount())
                    .add(item.getCount());
            orderItemSaleinvoutService.lambdaUpdate()
                    .set(OrderItemSaleOut::getReturnCount, outItem_returnCount)
                    .eq(OrderItemSaleOut::getId, outItem.getId())
                    .update();
            outItem.setReturnCount(outItem_returnCount);

            //5.销售详单回写累计退货数量
            BigDecimal saleItem_returnCount = (saleItem.getReturnCount() == null ? BigDecimal.ZERO : saleItem.getReturnCount())
                    .add(item.getCount());
            orderItemSaleService.lambdaUpdate()
                    .set(OrderItemSale::getReturnCount, saleItem_returnCount)
                    .eq(OrderItemSale::getId, saleItem.getId())
                    .update();
            saleItem.setReturnCount(saleItem_returnCount);

            //6.序列号恢复可用---并改挂到本次入库的仓库
            restoreReturnSerials(item_return, inventory);
            //7.销售出库详单记录退货的序列号---原serialCodes/serialCodeIds保持不变
            appendReturnSerialsToOutItems(item_return);
        }

        //7.回写退货单合计---count只统计产成品,totalCount为全部明细合计,sum为全量金额
        ordersSaleReturnService.lambdaUpdate()
                .set(OrdersSaleReturn::getCount, total_count_ccp)
                .set(OrdersSaleReturn::getTotalCount, total_count)
                .set(OrdersSaleReturn::getSum, total_sum)
                .eq(OrdersSaleReturn::getId, order_return.getId())
                .update();

        //8.销售出库单回写累计退货数量---只统计产成品
        BigDecimal out_returnCount = (outOrder.getReturnCount() == null ? BigDecimal.ZERO : outOrder.getReturnCount())
                .add(total_count_ccp);
        ordersSaleOutinvService.lambdaUpdate()
                .set(OrdersSaleOutinv::getReturnCount, out_returnCount)
                .eq(OrdersSaleOutinv::getId, outOrder.getId())
                .update();

        //9.销售订单回写累计退货数量---只统计产成品,该订单多个出库单的退货总量累计
        BigDecimal order_returnCount = (order.getReturnCount() == null ? BigDecimal.ZERO : order.getReturnCount())
                .add(total_count_ccp);
        ordersSaleService.lambdaUpdate()
                .set(OrdersSale::getReturnCount, order_returnCount)
                .eq(OrdersSale::getId, order.getId())
                .update();

        return Result.success(order_return.getId());
    }

    /**
     * 某张销售出库单的退货单列表
     */
    @GetMapping("/listByOrderOutinvId")
    public Result listByOrderOutinvId(long orderOutinvId) {
        List<OrdersSaleReturn> list = ordersSaleReturnService.lambdaQuery()
                .eq(OrdersSaleReturn::getOrderoutinvId, orderOutinvId)
                .eq(OrdersSaleReturn::getEnterpriseId, LansTools.getEnterPriseId())
                .orderByDesc(OrdersSaleReturn::getCreateTime)
                .list();
        return Result.success(list);
    }

    /**
     * 出库单详情页用---该出库单各出库明细的已退数量与已退序列号
     */
    @GetMapping("/getOutReturnInfoByOutinvId")
    public Result getOutReturnInfoByOutinvId(long orderOutinvId) {
        OrdersSaleOutinv outOrder = getSaleOutOrder(orderOutinvId);
        if (outOrder == null) {
            return Result.error("销售出库单不存在");
        }
        List<OrderItemSaleOut> list_items = orderItemSaleinvoutService.lambdaQuery()
                .eq(OrderItemSaleOut::getOrderId, orderOutinvId).list();
        List<Long> list_all_serial_ids = new ArrayList<>();
        for (OrderItemSaleOut itemOut : list_items) {
            itemOut.setList_return_serials(new ArrayList<>());
            if (itemOut.getReturnCount() == null) {
                itemOut.setReturnCount(BigDecimal.ZERO);
            }
            list_all_serial_ids.addAll(parseIds(itemOut.getReturnSerialCodeIds()));
        }
        //已退序列号取自出库详单的returnSerialCodeIds---订单入口与出库单入口的退货都会记录在此
        if (!list_all_serial_ids.isEmpty()) {
            List<TaskSerialProduct> list_serials = taskSerialProductService.lambdaQuery()
                    .in(TaskSerialProduct::getId, list_all_serial_ids)
                    .orderByAsc(TaskSerialProduct::getSerialCode)
                    .list();
            Map<Long, TaskSerialProduct> map_serial = list_serials.stream()
                    .collect(Collectors.toMap(TaskSerialProduct::getId, item -> item, (a, b) -> a));
            for (OrderItemSaleOut itemOut : list_items) {
                List<Long> ids = parseIds(itemOut.getReturnSerialCodeIds());
                if (!ids.isEmpty()) {
                    itemOut.setList_return_serials(ids.stream().map(map_serial::get).filter(Objects::nonNull).collect(Collectors.toList()));
                }
            }
        }
        return Result.success(list_items);
    }

    /**
     * 销售订单详情页用---该订单各销售明细累计已退货的序列号
     */
    @GetMapping("/listReturnSerialsBySaleOrderId")
    public Result listReturnSerialsBySaleOrderId(long orderSaleId) {
        OrdersSale order = getSaleOrder(orderSaleId);
        if (order == null) {
            return Result.error("销售订单不存在");
        }
        List<OrderItemSaleReturn> list_returned = orderItemSaleReturnService.lambdaQuery()
                .eq(OrderItemSaleReturn::getSaleOrderId, orderSaleId)
                .eq(OrderItemSaleReturn::getEnterpriseId, LansTools.getEnterPriseId())
                .list();
        Map<Long, Set<String>> map_serial_codes = new HashMap<>();
        for (OrderItemSaleReturn itemReturn : list_returned) {
            if (itemReturn.getSaleItemId() == null || StrUtil.isEmptyIfStr(itemReturn.getSerialCodes())) {
                continue;
            }
            Set<String> codes = map_serial_codes.computeIfAbsent(itemReturn.getSaleItemId(), k -> new LinkedHashSet<>());
            for (String code : itemReturn.getSerialCodes().split(",")) {
                if (StrUtil.isNotEmpty(code.trim())) {
                    codes.add(code.trim());
                }
            }
        }
        Map<Long, List<String>> data = new HashMap<>();
        for (Map.Entry<Long, Set<String>> entry : map_serial_codes.entrySet()) {
            data.put(entry.getKey(), new ArrayList<>(entry.getValue()));
        }
        return Result.success(data);
    }

    /**
     * 获取当前企业下的销售出库单
     */
    private OrdersSaleOutinv getSaleOutOrder(long orderOutinvId) {
        OrdersSaleOutinv outOrder = ordersSaleOutinvService.getById(orderOutinvId);
        if (outOrder == null || !Objects.equals(outOrder.getEnterpriseId(), LansTools.getEnterPriseId())) {
            return null;
        }
        return outOrder;
    }

    /**
     * 出库明细可退数量(仅按出库明细口径) = 出库数量 - 该出库明细累计已退货数量
     */
    private BigDecimal getOutItemMaxReturnable(OrderItemSaleOut itemOut) {
        BigDecimal invOutCount = itemOut.getInvOutCount() == null ? BigDecimal.ZERO : itemOut.getInvOutCount();
        BigDecimal outReturnCount = itemOut.getReturnCount() == null ? BigDecimal.ZERO : itemOut.getReturnCount();
        BigDecimal returnable = invOutCount.subtract(outReturnCount);
        return returnable.compareTo(BigDecimal.ZERO) > 0 ? returnable : BigDecimal.ZERO;
    }

    /**
     * 出库明细可退数量 = min(出库数量 - 该出库明细已退数量, 销售明细的可退数量)
     */
    private BigDecimal getOutReturnableCount(OrderItemSaleOut itemOut) {
        BigDecimal returnable = getOutItemMaxReturnable(itemOut);
        OrderItemSale saleItem = orderItemSaleService.getById(itemOut.getSaleItemId());
        if (saleItem != null) {
            BigDecimal saleReturnable = getReturnableCount(saleItem);
            if (returnable.compareTo(saleReturnable) > 0) {
                returnable = saleReturnable;
            }
        }
        return returnable;
    }

    /**
     * 出库明细可退的序列号id = 该出库明细的序列号 - 该销售明细已退货的序列号(销售订单入口退的也计入)
     */
    private List<Long> getOutReturnableSerialIds(OrderItemSaleOut itemOut) {
        List<Long> ids = new ArrayList<>();
        if (StrUtil.isEmptyIfStr(itemOut.getSerialCodeIds())) {
            return ids;
        }
        Set<Long> can_return = new LinkedHashSet<>(parseIds(itemOut.getSerialCodeIds()));
        if (can_return.isEmpty()) {
            return ids;
        }
        List<OrderItemSaleReturn> list_returned = orderItemSaleReturnService.lambdaQuery()
                .eq(OrderItemSaleReturn::getSaleItemId, itemOut.getSaleItemId()).list();
        for (OrderItemSaleReturn itemReturn : list_returned) {
            if (!StrUtil.isEmptyIfStr(itemReturn.getSerialCodeIds())) {
                can_return.removeAll(parseIds(itemReturn.getSerialCodeIds()));
            }
        }
        ids.addAll(can_return);
        return ids;
    }

    /**
     * 退货入库 + 写库存流水(销售订单退货与销售出库单退货共用)
     */
    private void saveReturnInventoryAndFlow(int enterpriseId, OrdersSaleReturn order_return, OrderItemSaleReturn item_return, Inventory inventory) {
        List<InventoryItems> list_inventoryItems = inventoryItemsService.lambdaQuery()
                .eq(InventoryItems::getGoodsId, item_return.getGoodsId())
                .eq(InventoryItems::getInventoryId, inventory.getId())
                .list();
        if (list_inventoryItems.isEmpty()) { //仓库中没有该货品
            InventoryItems inventoryItem = new InventoryItems();
            inventoryItem.setGoodsId(Long.valueOf(item_return.getGoodsId()));
            inventoryItem.setInventoryId(inventory.getId());
            inventoryItem.setDeptId(inventory.getDeptId());
            inventoryItem.setCount(item_return.getCount().toPlainString());
            inventoryItem.setCostPrice("0");
            inventoryItem.setEnterpriseId(enterpriseId);
            inventoryItemsService.save(inventoryItem);
            //新增时---保存的数量就是本次入库量---流水中的之前数量按0计算
            inventoryItem.setCount("0");
            inventoryFlowService.saveBySaleReturnItem(order_return, item_return, inventoryItem);
        } else {
            InventoryItems inventoryItem = list_inventoryItems.get(0);
            BigDecimal count_remain = new BigDecimal(inventoryItem.getCount()).add(item_return.getCount());
            inventoryItemsService.lambdaUpdate()
                    .set(InventoryItems::getCount, count_remain.toPlainString())
                    .eq(InventoryItems::getId, inventoryItem.getId())
                    .update();
            //传入更新之前的库存---流水内部自己计算入库后的数量
            inventoryFlowService.saveBySaleReturnItem(order_return, item_return, inventoryItem);
        }
    }

    /**
     * 退货序列号恢复可用---并改挂到本次入库的仓库
     */
    private void restoreReturnSerials(OrderItemSaleReturn item_return, Inventory inventory) {
        if (item_return.isSn() && !StrUtil.isEmptyIfStr(item_return.getSerialCodeIds())) {
            List<Long> list_ids = parseIds(item_return.getSerialCodeIds());
            if (!list_ids.isEmpty()) {
                taskSerialProductService.lambdaUpdate()
                        .set(TaskSerialProduct::isCanuse, true)
                        .set(TaskSerialProduct::getInventoryId, inventory.getId())
                        .set(TaskSerialProduct::getInventoryName, inventory.getInventoryName())
                        .in(TaskSerialProduct::getId, list_ids)
                        .update();
            }
        }
    }

    /**
     * 退货时在对应销售出库详单上记录退货的序列号(原serialCodeIds/serialCodes保持不变)
     * 出库单入口按saleOutItemId直接归属;订单入口按出库详单包含的退货序列号id归属
     */
    private void appendReturnSerialsToOutItems(OrderItemSaleReturn item_return) {
        if (!item_return.isSn()) {
            return;
        }
        List<Long> return_ids = parseIds(item_return.getSerialCodeIds());
        if (return_ids.isEmpty()) {
            return;
        }
        //序列号id与code对应关系
        Map<Long, String> map_id_code = new HashMap<>();
        List<TaskSerialProduct> list_serials = taskSerialProductService.listByIds(return_ids);
        if (list_serials != null) {
            for (TaskSerialProduct serial : list_serials) {
                if (serial.getSerialCode() != null) {
                    map_id_code.put(serial.getId(), serial.getSerialCode());
                }
            }
        }
        List<OrderItemSaleOut> list_out;
        boolean direct = item_return.getSaleOutItemId() != null;
        if (direct) {
            OrderItemSaleOut outItem = orderItemSaleinvoutService.getById(item_return.getSaleOutItemId());
            list_out = outItem == null ? new ArrayList<>() : List.of(outItem);
        } else if (item_return.getSaleItemId() != null) {
            list_out = orderItemSaleinvoutService.lambdaQuery()
                    .eq(OrderItemSaleOut::getSaleItemId, item_return.getSaleItemId())
                    .orderByAsc(OrderItemSaleOut::getId)
                    .list();
        } else {
            list_out = new ArrayList<>();
        }
        Set<Long> used_ids = new HashSet<>();
        for (OrderItemSaleOut itemOut : list_out) {
            List<Long> match_ids = new ArrayList<>();
            if (direct) {
                match_ids.addAll(return_ids);
            } else {
                List<Long> out_ids = parseIds(itemOut.getSerialCodeIds());
                for (Long serialId : return_ids) {
                    if (!used_ids.contains(serialId) && out_ids.contains(serialId)) {
                        match_ids.add(serialId);
                        used_ids.add(serialId);
                    }
                }
            }
            if (match_ids.isEmpty()) {
                continue;
            }
            Set<Long> all_ids = new LinkedHashSet<>(parseIds(itemOut.getReturnSerialCodeIds()));
            all_ids.addAll(match_ids);
            Set<String> all_codes = new LinkedHashSet<>(parseCodes(itemOut.getReturnSerialCodes()));
            for (Long serialId : match_ids) {
                String serialCode = map_id_code.get(serialId);
                if (StrUtil.isNotEmpty(serialCode)) {
                    all_codes.add(serialCode);
                }
            }
            orderItemSaleinvoutService.lambdaUpdate()
                    .set(OrderItemSaleOut::getReturnSerialCodeIds, all_ids.stream().map(String::valueOf).collect(Collectors.joining(",")))
                    .set(OrderItemSaleOut::getReturnSerialCodes, String.join(",", all_codes))
                    .eq(OrderItemSaleOut::getId, itemOut.getId())
                    .update();
        }
    }

    /**
     * 逗号分隔的id字符串转集合
     */
    private List<Long> parseIds(String ids) {
        List<Long> list = new ArrayList<>();
        if (StrUtil.isEmptyIfStr(ids)) {
            return list;
        }
        for (String id : ids.split(",")) {
            if (StrUtil.isNotEmpty(id.trim())) {
                list.add(Long.valueOf(id.trim()));
            }
        }
        return list;
    }

    /**
     * 逗号分隔的序列号字符串转集合
     */
    private List<String> parseCodes(String codes) {
        List<String> list = new ArrayList<>();
        if (StrUtil.isEmptyIfStr(codes)) {
            return list;
        }
        for (String code : codes.split(",")) {
            if (StrUtil.isNotEmpty(code.trim())) {
                list.add(code.trim());
            }
        }
        return list;
    }
}
