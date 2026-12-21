package com.lans.scm.controller.sale;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.common.MaterialTypes;
import com.lans.scm.common.SaleTypes;
import com.lans.scm.common.TaskSerialOutType;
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
 * 销售换货
 * 说明:
 * 1.仅序列号货品允许换货,一个序列号即一件货品一条源明细
 * 2.提交时库存增减并写流水(EXCHANGEIN 换货退回入库 / EXCHANGEOUT 换货出库),序列号可用状态变更
 * 3.销售出库详单与销售订单详单按方案A替换(数量大于1拆行,数量为1就地改写保留原行id),并重算单头金额
 * 4.所有换货相关接口都在此controller中,不改动原有销售相关接口
 */
@RestController
@RequestMapping("/saleExchange")
public class OrderExchangeController {

    @Autowired
    OrdersSaleOutinvService ordersSaleOutinvService;
    @Autowired
    OrderItemSaleinvoutService orderItemSaleinvoutService;
    @Autowired
    OrdersSaleService ordersSaleService;
    @Autowired
    OrderItemSaleService orderItemSaleService;
    @Autowired
    OrdersExchangeService ordersExchangeService;
    @Autowired
    OrderItemExchangeService orderItemExchangeService;
    @Autowired
    InventoryService inventoryService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    InventoryFlowService inventoryFlowService;
    @Autowired
    TaskSerialProductService taskSerialProductService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;

    /**
     * 校验出库单是否可换货(仅序列号明细且存在未退货的可用源序列号)
     */
    @GetMapping("/checkExchangeable")
    public Result checkExchangeable(@RequestParam Long orderoutinvId) {
        int enterpriseId = LansTools.getEnterPriseId();
        if (orderoutinvId == null) {
            return Result.error("请选择销售出库单");
        }
        OrdersSaleOutinv outOrder = ordersSaleOutinvService.getById(orderoutinvId);
        if (outOrder == null || !Objects.equals(outOrder.getEnterpriseId(), enterpriseId)) {
            return Result.error("销售出库单不存在");
        }
        List<OrderItemSaleOut> rows = buildSourceRows(outOrder);
        if (rows.isEmpty()) {
            return Result.error("当前销售出库单没有可换货的序列号货品");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("exchangeableCount", rows.size());
        return Result.success(data);
    }

    /**
     * 换货创建页数据:出库单/销售订单信息 + 按序列号展开的源明细行
     */
    @GetMapping("/getExchangePageData")
    public Result getExchangePageData(@RequestParam Long orderoutinvId) {
        int enterpriseId = LansTools.getEnterPriseId();
        if (orderoutinvId == null) {
            return Result.error("请选择销售出库单");
        }
        OrdersSaleOutinv outOrder = ordersSaleOutinvService.getById(orderoutinvId);
        if (outOrder == null || !Objects.equals(outOrder.getEnterpriseId(), enterpriseId)) {
            return Result.error("销售出库单不存在");
        }
        OrdersSale saleOrder = null;
        if (outOrder.getOrderSaleId() != null) {
            saleOrder = ordersSaleService.getById(outOrder.getOrderSaleId());
        }
        List<OrderItemSaleOut> rows = buildSourceRows(outOrder);
        List<OrdersExchange> list_exchanges = ordersExchangeService.lambdaQuery()
                .eq(OrdersExchange::getOrderoutinvId, outOrder.getId())
                .eq(OrdersExchange::getEnterpriseId, enterpriseId)
                .orderByDesc(OrdersExchange::getCreateTime)
                .list();
        Map<String, Object> data = new HashMap<>();
        data.put("outOrder", outOrder);
        data.put("saleOrder", saleOrder);
        data.put("list_source_rows", rows);
        data.put("list_exchanges", list_exchanges);
        data.put("exchangeCount", list_exchanges.size());
        return Result.success(data);
    }

    /**
     * 可用序列号列表(当前企业 canuse=1,支持手动输入序列号搜索)
     */
    @GetMapping("/listCanUseSerialCode")
    public Result listCanUseSerialCode(@RequestParam(required = false) String keyword) {
        int enterpriseId = LansTools.getEnterPriseId();
        LambdaQueryWrapper<TaskSerialProduct> wrapper = new LambdaQueryWrapper<TaskSerialProduct>()
                .eq(TaskSerialProduct::getEnterpriseId, enterpriseId)
                .eq(TaskSerialProduct::isCanuse, true);
        if (!StrUtil.isEmptyIfStr(keyword)) {
            wrapper.like(TaskSerialProduct::getSerialCode, keyword.trim());
        }
        wrapper.orderByAsc(TaskSerialProduct::getSerialCode).last("limit 100");
        List<TaskSerialProduct> list_serial = taskSerialProductService.list(wrapper);
        List<Map<String, Object>> result = new ArrayList<>();
        for (TaskSerialProduct serial : list_serial) {
            if (serial.getGoodsId() == null || serial.getInventoryId() == null) {
                continue;
            }
            Goods goods = goodsService.getById(serial.getGoodsId().intValue());
            if (goods == null || goods.getEnterpriseId() != enterpriseId) {
                continue;
            }
            Inventory inventory = inventoryService.getById(serial.getInventoryId());
            if (inventory == null || inventory.getEnterpriseId() != enterpriseId) {
                continue;
            }
            Map<String, Object> map = new HashMap<>();
            map.put("serialCodeId", serial.getId());
            map.put("serialCode", serial.getSerialCode());
            map.put("goodsId", goods.getId());
            map.put("goodsName", goods.getName());
            map.put("goodsSpec", goods.getSpec());
            map.put("goodsUnit", getBaseUnitName(goods));
            map.put("saleType", goods.getSaleType());
            map.put("sn", goods.isSn());
            map.put("inventoryId", inventory.getId());
            map.put("inventoryName", inventory.getInventoryName());
            result.add(map);
        }
        return Result.success(result);
    }

    /**
     * 提交换货
     */
    @PostMapping("/submit")
    @Transactional(rollbackFor = Exception.class)
    public Result submit(@RequestBody OrdersExchange order) {
        int enterpriseId = LansTools.getEnterPriseId();

        // ========== 第一遍:全量校验,不做任何写操作 ==========
        if (order == null || order.getOrderoutinvId() == null) {
            return Result.error("请选择销售出库单");
        }
        if (StrUtil.isEmptyIfStr(order.getReason())) {
            return Result.error("请填写换货原因");
        }
        if (order.getList_items() == null || order.getList_items().isEmpty()) {
            return Result.error("请至少添加一条换货明细");
        }
        OrdersSaleOutinv outOrder = ordersSaleOutinvService.getById(order.getOrderoutinvId());
        if (outOrder == null || !Objects.equals(outOrder.getEnterpriseId(), enterpriseId)) {
            return Result.error("销售出库单不存在");
        }
        if (outOrder.getOrderSaleId() == null) {
            return Result.error("销售出库单未关联销售订单");
        }
        OrdersSale saleOrder = ordersSaleService.getById(outOrder.getOrderSaleId());
        if (saleOrder == null || !Objects.equals(saleOrder.getEnterpriseId(), enterpriseId)) {
            return Result.error("原销售订单不存在");
        }

        List<OrderItemSaleOut> allOutItems = orderItemSaleinvoutService.lambdaQuery()
                .eq(OrderItemSaleOut::getOrderId, outOrder.getId()).list();
        Map<Long, OrderItemSaleOut> outItemMap = allOutItems.stream()
                .collect(Collectors.toMap(OrderItemSaleOut::getId, i -> i, (a, b) -> a));
        List<OrderItemSale> allSaleItems = orderItemSaleService.lambdaQuery()
                .eq(OrderItemSale::getOrderId, saleOrder.getId()).list();
        Map<Long, OrderItemSale> saleItemMap = allSaleItems.stream()
                .collect(Collectors.toMap(OrderItemSale::getId, i -> i, (a, b) -> a));

        Map<Long, BigDecimal> remainOutCountMap = new HashMap<>();
        allOutItems.forEach(i -> remainOutCountMap.put(i.getId(),
                i.getInvOutCount() == null ? BigDecimal.ZERO : i.getInvOutCount()));
        Map<Long, BigDecimal> remainSaleCountMap = new HashMap<>();
        allSaleItems.forEach(i -> remainSaleCountMap.put(i.getId(),
                i.getOrderCount() == null ? BigDecimal.ZERO : i.getOrderCount()));

        Set<Long> oldSerialSeen = new HashSet<>();
        Set<Long> newSerialSeen = new HashSet<>();
        Map<String, BigDecimal> stockNeedMap = new HashMap<>();
        List<ExchangeRowCtx> ctxList = new ArrayList<>();

        for (OrderItemExchange input : order.getList_items()) {
            if (input == null || input.getSaleOutItemId() == null) {
                return Result.error("换货明细缺少原出库详单");
            }
            OrderItemSaleOut outItem = outItemMap.get(input.getSaleOutItemId());
            if (outItem == null) {
                return Result.error("原出库详单不存在或不属于当前出库单");
            }
            if (!outItem.isSn()) {
                return Result.error("非序列号货品不允许换货");
            }
            if (outItem.getInventoryId() == null) {
                return Result.error("原出库详单未记录出库仓库,无法换货");
            }
            if (input.getOldSerialCodeId() == null) {
                return Result.error("换货明细缺少原序列号");
            }
            OrderItemSale saleItem = saleItemMap.get(outItem.getSaleItemId());
            if (saleItem == null) {
                return Result.error("原销售详单不存在或不属于当前销售订单");
            }

            // 原序列号校验
            TaskSerialProduct oldSerial = taskSerialProductService.getById(input.getOldSerialCodeId());
            if (oldSerial == null || !Objects.equals(oldSerial.getEnterpriseId(), enterpriseId)) {
                return Result.error("原序列号不存在");
            }
            List<Long> outItemSerialIds = parseIds(outItem.getSerialCodeIds());
            if (!outItemSerialIds.contains(input.getOldSerialCodeId())) {
                return Result.error("原序列号[" + oldSerial.getSerialCode() + "]不属于该出库明细");
            }
            //已退货序列号取自本出库详单的returnSerialCodeIds(原始serialCodeIds保持不变)
            Set<Long> returnedIds = new HashSet<>(parseIds(outItem.getReturnSerialCodeIds()));
            if (returnedIds.contains(input.getOldSerialCodeId())) {
                return Result.error("原序列号[" + oldSerial.getSerialCode() + "]已退货,不能换货");
            }
            if (!oldSerialSeen.add(input.getOldSerialCodeId())) {
                return Result.error("原序列号[" + oldSerial.getSerialCode() + "]重复提交");
            }

            // 数量模拟校验(同次提交可能对同一详单多行换货)
            BigDecimal remOut = remainOutCountMap.get(outItem.getId());
            if (remOut == null || remOut.compareTo(BigDecimal.ONE) < 0) {
                return Result.error("出库明细可换数量不足");
            }
            boolean splitOut = remOut.compareTo(BigDecimal.ONE) > 0;
            remainOutCountMap.put(outItem.getId(), remOut.subtract(BigDecimal.ONE));

            BigDecimal remSale = remainSaleCountMap.get(saleItem.getId());
            if (remSale == null || remSale.compareTo(BigDecimal.ONE) < 0) {
                return Result.error("销售明细可换数量不足");
            }
            boolean splitSale = remSale.compareTo(BigDecimal.ONE) > 0;
            remainSaleCountMap.put(saleItem.getId(), remSale.subtract(BigDecimal.ONE));
            if (splitOut && !splitSale) {
                return Result.error("销售明细数量与出库明细数量不一致,无法换货");
            }

            // 新序列号校验
            if (input.getSerialCodeId() == null) {
                return Result.error("请选择新序列号");
            }
            if (input.getSerialCodeId().equals(input.getOldSerialCodeId())) {
                return Result.error("新序列号不能与原序列号相同");
            }
            if (!newSerialSeen.add(input.getSerialCodeId())) {
                return Result.error("新序列号重复提交");
            }
            TaskSerialProduct newSerial = taskSerialProductService.getById(input.getSerialCodeId());
            if (newSerial == null || !Objects.equals(newSerial.getEnterpriseId(), enterpriseId)) {
                return Result.error("新序列号不存在或不属于当前企业");
            }
            if (!newSerial.isCanuse()) {
                return Result.error("新序列号[" + newSerial.getSerialCode() + "]不可用");
            }
            if (newSerial.getGoodsId() == null || newSerial.getInventoryId() == null) {
                return Result.error("新序列号[" + newSerial.getSerialCode() + "]未关联货品或仓库");
            }
            Goods newGoods = goodsService.getById(newSerial.getGoodsId().intValue());
            if (newGoods == null || newGoods.getEnterpriseId() != enterpriseId) {
                return Result.error("新序列号对应货品不存在");
            }
            if (!newGoods.isSn()) {
                return Result.error("新序列号对应货品非序列号货品");
            }
            Inventory newInventory = inventoryService.getById(newSerial.getInventoryId());
            if (newInventory == null || newInventory.getEnterpriseId() != enterpriseId) {
                return Result.error("新序列号对应仓库不存在");
            }
            Inventory oldInventory = inventoryService.getById(outItem.getInventoryId());
            if (oldInventory == null || oldInventory.getEnterpriseId() != enterpriseId) {
                return Result.error("原出库仓库不存在");
            }

            // 单价金额校验
            if (input.getPrice() == null || input.getPrice().compareTo(BigDecimal.ZERO) < 0) {
                return Result.error("请填写正确的换货单价");
            }
            BigDecimal newPrice = input.getPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal newSum = newPrice.multiply(BigDecimal.ONE).setScale(2, RoundingMode.HALF_UP);
            BigDecimal oldPrice = saleItem.getPrice() != null ? saleItem.getPrice()
                    : (outItem.getPrice() != null ? outItem.getPrice() : BigDecimal.ZERO);
            BigDecimal oldSum = oldPrice.multiply(BigDecimal.ONE).setScale(2, RoundingMode.HALF_UP);

            String stockKey = newGoods.getId() + "_" + newInventory.getId();
            stockNeedMap.merge(stockKey, BigDecimal.ONE, BigDecimal::add);

            ExchangeRowCtx ctx = new ExchangeRowCtx();
            ctx.outItem = outItem;
            ctx.saleItem = saleItem;
            ctx.oldSerial = oldSerial;
            ctx.newSerial = newSerial;
            ctx.newGoods = newGoods;
            ctx.newInventory = newInventory;
            ctx.oldInventory = oldInventory;
            ctx.newPrice = newPrice;
            ctx.newSum = newSum;
            ctx.oldPrice = oldPrice;
            ctx.oldSum = oldSum;
            ctx.splitOut = splitOut;
            ctx.splitSale = splitSale;
            ctxList.add(ctx);
        }
        if (ctxList.isEmpty()) {
            return Result.error("请至少添加一条换货明细");
        }

        // 新货库存校验(同次提交按货品+仓库累计)
        for (Map.Entry<String, BigDecimal> entry : stockNeedMap.entrySet()) {
            String[] keys = entry.getKey().split("_");
            int goodsId = Integer.parseInt(keys[0]);
            int inventoryId = Integer.parseInt(keys[1]);
            InventoryItems inventoryItem = getInventoryItem(goodsId, inventoryId);
            if (inventoryItem == null) {
                Goods goods = goodsService.getById(goodsId);
                return Result.error("新货库存不足:货品[" + (goods == null ? goodsId : goods.getName()) + "]在该仓库无库存");
            }
            BigDecimal available = parseCount(inventoryItem.getCount());
            if (available.compareTo(entry.getValue()) < 0) {
                Goods goods = goodsService.getById(goodsId);
                return Result.error("新货库存不足:货品[" + (goods == null ? goodsId : goods.getName()) + "]库存数量不足");
            }
        }

        // ========== 第二遍:写入 ==========
        OrdersExchange exchange = new OrdersExchange();
        exchange.setCode("EX" + DateUtils.get_hms());
        exchange.setOrderoutinvId(outOrder.getId());
        exchange.setOrderoutinvCode(outOrder.getCode());
        exchange.setOrderSaleId(saleOrder.getId());
        exchange.setOrderSaleCode(saleOrder.getCode());
        exchange.setCustomerId(saleOrder.getCustomerId() != null ? saleOrder.getCustomerId() : outOrder.getCustomerId());
        exchange.setCustomerName(saleOrder.getCustomerName() != null ? saleOrder.getCustomerName() : outOrder.getCustomerName());
        exchange.setLinkman(saleOrder.getLinkman());
        exchange.setLinkphone(saleOrder.getLinkphone() != null ? saleOrder.getLinkphone() : null);
        exchange.setCustomerAddress(saleOrder.getCustomerAddress());
        exchange.setCount(new BigDecimal(ctxList.size()));
        exchange.setSum(ctxList.stream().map(c -> c.newSum).reduce(BigDecimal.ZERO, BigDecimal::add));
        exchange.setOldSum(ctxList.stream().map(c -> c.oldSum).reduce(BigDecimal.ZERO, BigDecimal::add));
        exchange.setReason(order.getReason().trim());
        exchange.setPs(order.getPs());
        exchange.setEnterpriseId(enterpriseId);
        ordersExchangeService.save(exchange);

        for (ExchangeRowCtx ctx : ctxList) {
            OrderItemExchange item = new OrderItemExchange();
            item.setOrderId(exchange.getId());
            item.setOrderoutinvId(outOrder.getId());
            item.setSaleOutItemId(ctx.outItem.getId());
            item.setOrderSaleId(saleOrder.getId());
            item.setSaleItemId(ctx.saleItem.getId());
            // 新货信息
            item.setGoodsId(ctx.newGoods.getId());
            item.setGoodsName(ctx.newGoods.getName());
            item.setGoodsSpec(ctx.newGoods.getSpec());
            item.setGoodsUnit(getBaseUnitName(ctx.newGoods));
            item.setSaleType(ctx.newGoods.getSaleType());
            item.setSn(true);
            item.setPrice(ctx.newPrice);
            item.setCount(BigDecimal.ONE);
            item.setSum(ctx.newSum);
            item.setSerialCodeId(ctx.newSerial.getId());
            item.setSerialCode(ctx.newSerial.getSerialCode());
            item.setInventoryId(ctx.newInventory.getId());
            item.setInventoryName(ctx.newInventory.getInventoryName());
            // 原货快照
            item.setOldGoodsId(ctx.outItem.getGoodsId());
            item.setOldGoodsName(ctx.outItem.getGoodsName());
            item.setOldGoodsSpec(ctx.outItem.getGoodsSpec());
            item.setOldGoodsUnit(ctx.outItem.getGoodsUnit());
            item.setOldSaleType(ctx.outItem.getSaleType());
            item.setOldSn(true);
            item.setOldPrice(ctx.oldPrice);
            item.setOldSum(ctx.oldSum);
            item.setOldSerialCodeId(ctx.oldSerial.getId());
            item.setOldSerialCode(ctx.oldSerial.getSerialCode());
            item.setOldInventoryId(ctx.oldInventory.getId());
            item.setOldInventoryName(ctx.oldInventory.getInventoryName());
            item.setEnterpriseId(enterpriseId);
            orderItemExchangeService.save(item);

            // 库存:旧货退回原出库仓库 +1,写换货退回入库流水
            InventoryItems oldInvItem = getInventoryItem(ctx.outItem.getGoodsId(), ctx.oldInventory.getId());
            if (oldInvItem == null) {
                InventoryItems created = new InventoryItems();
                created.setGoodsId(Long.valueOf(ctx.outItem.getGoodsId()));
                created.setInventoryId(ctx.oldInventory.getId());
                created.setDeptId(ctx.oldInventory.getDeptId());
                created.setCount(BigDecimal.ONE.toPlainString());
                created.setCostPrice("0");
                created.setEnterpriseId(enterpriseId);
                inventoryItemsService.save(created);
                created.setCount("0");
                inventoryFlowService.saveByExchangeInItem(exchange, item, created);
            } else {
                BigDecimal before = parseCount(oldInvItem.getCount());
                BigDecimal after = before.add(BigDecimal.ONE);
                inventoryItemsService.lambdaUpdate()
                        .set(InventoryItems::getCount, after.toPlainString())
                        .eq(InventoryItems::getId, oldInvItem.getId())
                        .update();
                inventoryFlowService.saveByExchangeInItem(exchange, item, oldInvItem);
            }

            // 库存:新货出库 -1,写换货出库流水
            InventoryItems newInvItem = getInventoryItem(ctx.newGoods.getId(), ctx.newInventory.getId());
            if (newInvItem == null) {
                throw new IllegalStateException("新货库存不存在");
            }
            BigDecimal newBefore = parseCount(newInvItem.getCount());
            if (newBefore.compareTo(BigDecimal.ONE) < 0) {
                throw new IllegalStateException("新货库存不足");
            }
            BigDecimal newAfter = newBefore.subtract(BigDecimal.ONE);
            inventoryItemsService.lambdaUpdate()
                    .set(InventoryItems::getCount, newAfter.toPlainString())
                    .eq(InventoryItems::getId, newInvItem.getId())
                    .update();
            inventoryFlowService.saveByExchangeOutItem(exchange, item, newInvItem);

            // 序列号:旧序列号恢复可用并回挂原出库仓库;新序列号置不可用并追加换货使用类型
            taskSerialProductService.lambdaUpdate()
                    .set(TaskSerialProduct::isCanuse, true)
                    .set(TaskSerialProduct::getInventoryId, ctx.oldInventory.getId())
                    .set(TaskSerialProduct::getInventoryName, ctx.oldInventory.getInventoryName())
                    .eq(TaskSerialProduct::getId, ctx.oldSerial.getId())
                    .update();
            taskSerialProductService.updateOutTypes(
                    Collections.singletonList(ctx.newSerial.getId()), TaskSerialOutType.OUT_TYPE_EXCHANGE);

            // 明细替换:销售详单
            OrderItemSale freshSaleItem = orderItemSaleService.getById(ctx.saleItem.getId());
            Long newSaleItemId;
            if (ctx.splitSale) {
                BigDecimal oldOrderCount = freshSaleItem.getOrderCount();
                BigDecimal newOrderCount = oldOrderCount.subtract(BigDecimal.ONE);
                BigDecimal oldOutTotal = freshSaleItem.getOutInvTotalCount() == null
                        ? BigDecimal.ZERO : freshSaleItem.getOutInvTotalCount();
                BigDecimal newOutTotal = oldOutTotal.compareTo(BigDecimal.ONE) > 0
                        ? oldOutTotal.subtract(BigDecimal.ONE) : BigDecimal.ZERO;
                BigDecimal oldItemSum = (freshSaleItem.getPrice() == null ? BigDecimal.ZERO : freshSaleItem.getPrice())
                        .multiply(newOrderCount).setScale(2, RoundingMode.HALF_UP);
                orderItemSaleService.lambdaUpdate()
                        .set(OrderItemSale::getOrderCount, newOrderCount)
                        .set(OrderItemSale::getOutInvTotalCount, newOutTotal)
                        .set(OrderItemSale::getItemSum, oldItemSum)
                        .eq(OrderItemSale::getId, freshSaleItem.getId())
                        .update();
                OrderItemSale newSaleItem = buildNewSaleItem(freshSaleItem, ctx.newGoods, ctx.newPrice, ctx.newSum);
                orderItemSaleService.save(newSaleItem);
                if (freshSaleItem.getCreateTime() != null) {
                    orderItemSaleService.lambdaUpdate()
                            .set(OrderItemSale::getCreateTime, freshSaleItem.getCreateTime())
                            .eq(OrderItemSale::getId, newSaleItem.getId())
                            .update();
                }
                newSaleItemId = newSaleItem.getId();
            } else {
                Goods newGoods = ctx.newGoods;
                Integer spuId = null;
                String spuName = null;
                if (newGoods.getPid() != null) {
                    Goods goods_spu = goodsService.getById(newGoods.getPid());
                    if (goods_spu != null) {
                        spuId = goods_spu.getId();
                        spuName = goods_spu.getName();
                    }
                }
                orderItemSaleService.lambdaUpdate()
                        .set(OrderItemSale::getGoodsId, newGoods.getId())
                        .set(OrderItemSale::getGoodsName, newGoods.getName())
                        .set(OrderItemSale::getGoodsSpec, newGoods.getSpec())
                        .set(OrderItemSale::getGoodsUnit, getBaseUnitName(newGoods))
                        .set(OrderItemSale::getSaleType, newGoods.getSaleType())
                        .set(OrderItemSale::getMaterialTypes, newGoods.getMaterialTypes())
                        .set(OrderItemSale::isSn, true)
                        .set(OrderItemSale::getPrice, ctx.newPrice)
                        .set(OrderItemSale::getItemSum, ctx.newSum)
                        .set(OrderItemSale::getSpuId, spuId)
                        .set(OrderItemSale::getSpuName, spuName)
                        .eq(OrderItemSale::getId, freshSaleItem.getId())
                        .update();
                newSaleItemId = freshSaleItem.getId();
            }

            // 明细替换:出库详单
            OrderItemSaleOut freshOutItem = orderItemSaleinvoutService.getById(ctx.outItem.getId());
            Long newSaleOutItemId;
            if (ctx.splitOut) {
                BigDecimal oldInvOutCount = freshOutItem.getInvOutCount();
                BigDecimal newInvOutCount = oldInvOutCount.subtract(BigDecimal.ONE);
                BigDecimal unitPrice = freshOutItem.getPrice() != null ? freshOutItem.getPrice() : ctx.oldPrice;
                BigDecimal oldOutSum = unitPrice.multiply(newInvOutCount).setScale(2, RoundingMode.HALF_UP);
                String[] remaining = removeSerialFromItem(freshOutItem, ctx.oldSerial.getId());
                BigDecimal oldOrderCount = freshOutItem.getOrderCount() == null ? null
                        : freshOutItem.getOrderCount().subtract(BigDecimal.ONE).max(BigDecimal.ZERO);
                orderItemSaleinvoutService.lambdaUpdate()
                        .set(OrderItemSaleOut::getInvOutCount, newInvOutCount)
                        .set(OrderItemSaleOut::getSum, oldOutSum)
                        .set(OrderItemSaleOut::getOrderCount, oldOrderCount)
                        .set(OrderItemSaleOut::getSerialCodeIds, remaining[0])
                        .set(OrderItemSaleOut::getSerialCodes, remaining[1])
                        .eq(OrderItemSaleOut::getId, freshOutItem.getId())
                        .update();
                OrderItemSaleOut newOutItem = buildNewOutItem(freshOutItem, ctx, newSaleItemId,
                        newBefore, newAfter);
                orderItemSaleinvoutService.save(newOutItem);
                if (freshOutItem.getCreateTime() != null) {
                    orderItemSaleinvoutService.lambdaUpdate()
                            .set(OrderItemSaleOut::getCreateTime, freshOutItem.getCreateTime())
                            .eq(OrderItemSaleOut::getId, newOutItem.getId())
                            .update();
                }
                newSaleOutItemId = newOutItem.getId();
            } else {
                orderItemSaleinvoutService.lambdaUpdate()
                        .set(OrderItemSaleOut::getGoodsId, ctx.newGoods.getId())
                        .set(OrderItemSaleOut::getGoodsName, ctx.newGoods.getName())
                        .set(OrderItemSaleOut::getGoodsSpec, ctx.newGoods.getSpec())
                        .set(OrderItemSaleOut::getGoodsUnit, getBaseUnitName(ctx.newGoods))
                        .set(OrderItemSaleOut::isSn, true)
                        .set(OrderItemSaleOut::getSaleType, ctx.newGoods.getSaleType())
                        .set(OrderItemSaleOut::getMaterialTypes, ctx.newGoods.getMaterialTypes())
                        .set(OrderItemSaleOut::getPrice, ctx.newPrice)
                        .set(OrderItemSaleOut::getSum, ctx.newSum)
                        .set(OrderItemSaleOut::getInvOutCount, BigDecimal.ONE)
                        .set(OrderItemSaleOut::getOrderCount, BigDecimal.ONE)
                        .set(OrderItemSaleOut::getSerialCodeIds, String.valueOf(ctx.newSerial.getId()))
                        .set(OrderItemSaleOut::getSerialCodes, ctx.newSerial.getSerialCode())
                        .set(OrderItemSaleOut::getInventoryId, ctx.newInventory.getId())
                        .set(OrderItemSaleOut::getInventoryName, ctx.newInventory.getInventoryName())
                        .set(OrderItemSaleOut::getInventoryCount, newBefore)
                        .set(OrderItemSaleOut::getJyCount, newAfter)
                        .set(OrderItemSaleOut::getSaleItemId, newSaleItemId)
                        .eq(OrderItemSaleOut::getId, freshOutItem.getId())
                        .update();
                newSaleOutItemId = freshOutItem.getId();
            }

            orderItemExchangeService.lambdaUpdate()
                    .set(OrderItemExchange::getNewSaleOutItemId, newSaleOutItemId)
                    .set(OrderItemExchange::getNewSaleItemId, newSaleItemId)
                    .eq(OrderItemExchange::getId, item.getId())
                    .update();
        }

        // 重算单头金额与数量
        recalcOutOrderTotal(outOrder.getId());
        recalcSaleOrderTotal(saleOrder.getId());

        return Result.success(exchange.getId());
    }

    /**
     * 某出库单的换货单列表(列表页多条弹窗用)
     */
    @GetMapping("/listByOrderOutinvId")
    public Result listByOrderOutinvId(@RequestParam Long orderoutinvId) {
        int enterpriseId = LansTools.getEnterPriseId();
        if (orderoutinvId == null) {
            return Result.success(new ArrayList<OrdersExchange>());
        }
        List<OrdersExchange> list = ordersExchangeService.lambdaQuery()
                .eq(OrdersExchange::getOrderoutinvId, orderoutinvId)
                .eq(OrdersExchange::getEnterpriseId, enterpriseId)
                .orderByDesc(OrdersExchange::getCreateTime)
                .orderByDesc(OrdersExchange::getId)
                .list();
        return Result.success(list);
    }

    /**
     * 批量查各出库单的换货单数量(列表页换货数量列)
     */
    @GetMapping("/listOutExchangeCounts")
    public Result listOutExchangeCounts(@RequestParam String orderoutinvIds) {
        int enterpriseId = LansTools.getEnterPriseId();
        Map<String, Long> result = new HashMap<>();
        if (StrUtil.isEmptyIfStr(orderoutinvIds)) {
            return Result.success(result);
        }
        List<Long> ids = new ArrayList<>();
        for (String id : orderoutinvIds.split(",")) {
            if (StrUtil.isNotEmpty(id.trim())) {
                ids.add(Long.valueOf(id.trim()));
            }
        }
        if (ids.isEmpty()) {
            return Result.success(result);
        }
        List<OrdersExchange> list = ordersExchangeService.lambdaQuery()
                .in(OrdersExchange::getOrderoutinvId, ids)
                .eq(OrdersExchange::getEnterpriseId, enterpriseId)
                .list();
        for (OrdersExchange exchange : list) {
            String key = String.valueOf(exchange.getOrderoutinvId());
            result.put(key, result.getOrDefault(key, 0L) + 1);
        }
        return Result.success(result);
    }

    /**
     * 换货单详情
     */
    @GetMapping("/getExchangeDetailById")
    public Result getExchangeDetailById(@RequestParam Long exchangeId) {
        int enterpriseId = LansTools.getEnterPriseId();
        OrdersExchange exchange = ordersExchangeService.getById(exchangeId);
        if (exchange == null || !Objects.equals(exchange.getEnterpriseId(), enterpriseId)) {
            return Result.error("换货单不存在");
        }
        List<OrderItemExchange> items = orderItemExchangeService.lambdaQuery()
                .eq(OrderItemExchange::getOrderId, exchangeId)
                .orderByAsc(OrderItemExchange::getId)
                .list();
        for (OrderItemExchange item : items) {
            item.setExchangeCode(exchange.getCode());
            item.setReason(exchange.getReason());
            item.setExchangeTime(exchange.getCreateTime());
        }
        exchange.setList_items(items);
        if (exchange.getOrderSaleId() != null) {
            exchange.setSaleOrder(ordersSaleService.getById(exchange.getOrderSaleId()));
        }
        if (exchange.getOrderoutinvId() != null) {
            exchange.setOutOrder(ordersSaleOutinvService.getById(exchange.getOrderoutinvId()));
        }
        return Result.success(exchange);
    }

    /**
     * 换货查看页数据(方案A:按出库单查看,序列号逐行+最近换货信息+换货次数+替换历史)
     */
    @GetMapping("/getExchangeViewData")
    public Result getExchangeViewData(@RequestParam Long orderoutinvId,
                                      @RequestParam(required = false) Long exchangeId) {
        int enterpriseId = LansTools.getEnterPriseId();
        if (orderoutinvId == null) {
            return Result.error("请选择销售出库单");
        }
        OrdersSaleOutinv outOrder = ordersSaleOutinvService.getById(orderoutinvId);
        if (outOrder == null || !Objects.equals(outOrder.getEnterpriseId(), enterpriseId)) {
            return Result.error("销售出库单不存在");
        }
        OrdersSale saleOrder = null;
        if (outOrder.getOrderSaleId() != null) {
            saleOrder = ordersSaleService.getById(outOrder.getOrderSaleId());
        }
        List<OrdersExchange> list_exchanges = ordersExchangeService.lambdaQuery()
                .eq(OrdersExchange::getOrderoutinvId, outOrder.getId())
                .eq(OrdersExchange::getEnterpriseId, enterpriseId)
                .orderByAsc(OrdersExchange::getCreateTime)
                .orderByAsc(OrdersExchange::getId)
                .list();
        Map<Long, OrdersExchange> exchangeMap = list_exchanges.stream()
                .collect(Collectors.toMap(OrdersExchange::getId, e -> e, (a, b) -> a));
        List<OrderItemExchange> allExchangeItems = new ArrayList<>();
        if (!exchangeMap.isEmpty()) {
            allExchangeItems = orderItemExchangeService.lambdaQuery()
                    .in(OrderItemExchange::getOrderId, exchangeMap.keySet())
                    .orderByAsc(OrderItemExchange::getId)
                    .list();
        }
        Map<Long, List<OrderItemExchange>> historyByNewOutItem = new HashMap<>();
        for (OrderItemExchange item : allExchangeItems) {
            OrdersExchange header = exchangeMap.get(item.getOrderId());
            if (header != null) {
                item.setExchangeCode(header.getCode());
                item.setReason(header.getReason());
                item.setExchangeTime(header.getCreateTime() != null ? header.getCreateTime() : item.getCreateTime());
            }
            if (item.getNewSaleOutItemId() != null) {
                historyByNewOutItem.computeIfAbsent(item.getNewSaleOutItemId(), k -> new ArrayList<>()).add(item);
            }
        }

        List<OrderItemSaleOut> allOutItems = orderItemSaleinvoutService.lambdaQuery()
                .eq(OrderItemSaleOut::getOrderId, outOrder.getId())
                .orderByAsc(OrderItemSaleOut::getId)
                .list();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (OrderItemSaleOut outItem : allOutItems) {
            if (!outItem.isSn()) {
                continue;
            }
            List<Long> serialIds = parseIds(outItem.getSerialCodeIds());
            if (serialIds.isEmpty()) {
                continue;
            }
            //剔除本出库详单记录的已退货序列号(原始serialCodeIds保持不变)
            Set<Long> returnedIds = new HashSet<>(parseIds(outItem.getReturnSerialCodeIds()));
            List<Long> availableIds = serialIds.stream().filter(id -> !returnedIds.contains(id))
                    .collect(Collectors.toList());
            if (availableIds.isEmpty()) {
                continue;
            }
            Map<Long, TaskSerialProduct> serialMap = taskSerialProductService.listByIds(availableIds).stream()
                    .collect(Collectors.toMap(TaskSerialProduct::getId, s -> s, (a, b) -> a));
            List<OrderItemExchange> history = historyByNewOutItem.getOrDefault(outItem.getId(), new ArrayList<>());
            for (Long serialId : availableIds) {
                TaskSerialProduct serial = serialMap.get(serialId);
                if (serial == null) {
                    continue;
                }
                Map<String, Object> row = new HashMap<>();
                row.put("outItemId", outItem.getId());
                row.put("saleItemId", outItem.getSaleItemId());
                row.put("goodsId", outItem.getGoodsId());
                row.put("goodsName", outItem.getGoodsName());
                row.put("goodsSpec", outItem.getGoodsSpec());
                row.put("goodsUnit", outItem.getGoodsUnit());
                row.put("serialCodeId", serial.getId());
                row.put("serialCode", serial.getSerialCode());
                row.put("price", outItem.getPrice());
                row.put("sum", outItem.getPrice() == null ? null : outItem.getPrice().setScale(2, RoundingMode.HALF_UP));
                row.put("inventoryId", outItem.getInventoryId());
                row.put("inventoryName", outItem.getInventoryName());
                row.put("exchangeCount", history.size());
                row.put("lastExchange", history.isEmpty() ? null : history.get(history.size() - 1));
                row.put("history", history);
                rows.add(row);
            }
        }

        Long totalCount = list_exchanges.stream()
                .map(e -> e.getCount() == null ? BigDecimal.ZERO : e.getCount())
                .reduce(BigDecimal.ZERO, BigDecimal::add).longValue();

        Map<String, Object> data = new HashMap<>();
        data.put("outOrder", outOrder);
        data.put("saleOrder", saleOrder);
        data.put("list_exchanges", list_exchanges);
        data.put("exchangeCount", list_exchanges.size());
        data.put("exchangeTotalCount", totalCount);
        data.put("rows", rows);
        data.put("focusExchangeId", exchangeId);
        return Result.success(data);
    }

    // ==================== 私有方法 ====================

    /**
     * 构建左侧源明细行:仅序列号明细,一个序列号一行,剔除已退货序列号
     */
    private List<OrderItemSaleOut> buildSourceRows(OrdersSaleOutinv outOrder) {
        List<OrderItemSaleOut> list_out_items = orderItemSaleinvoutService.lambdaQuery()
                .eq(OrderItemSaleOut::getOrderId, outOrder.getId())
                .orderByAsc(OrderItemSaleOut::getId)
                .list();
        if (list_out_items.isEmpty()) {
            return new ArrayList<>();
        }
        List<OrderItemSale> list_sale_items = orderItemSaleService.lambdaQuery()
                .eq(OrderItemSale::getOrderId, outOrder.getOrderSaleId())
                .list();
        Map<Long, OrderItemSale> saleItemMap = list_sale_items.stream()
                .collect(Collectors.toMap(OrderItemSale::getId, i -> i, (a, b) -> a));

        List<OrderItemSaleOut> rows = new ArrayList<>();
        for (OrderItemSaleOut outItem : list_out_items) {
            if (!outItem.isSn() || outItem.getInventoryId() == null) {
                continue;
            }
            //当前可换序列号 = 本出库详单serialCodeIds - 本出库详单returnSerialCodeIds
            List<Long> serialIds = parseIds(outItem.getSerialCodeIds());
            if (serialIds.isEmpty()) {
                continue;
            }
            Set<Long> returnedIds = new HashSet<>(parseIds(outItem.getReturnSerialCodeIds()));
            List<Long> availableIds = serialIds.stream().filter(id -> !returnedIds.contains(id))
                    .collect(Collectors.toList());
            if (availableIds.isEmpty()) {
                continue;
            }
            Map<Long, TaskSerialProduct> serialMap = taskSerialProductService.listByIds(availableIds).stream()
                    .collect(Collectors.toMap(TaskSerialProduct::getId, s -> s, (a, b) -> a));
            OrderItemSale saleItem = saleItemMap.get(outItem.getSaleItemId());
            BigDecimal oldPrice = saleItem != null && saleItem.getPrice() != null ? saleItem.getPrice()
                    : (outItem.getPrice() != null ? outItem.getPrice() : BigDecimal.ZERO);
            for (Long serialId : availableIds) {
                TaskSerialProduct serial = serialMap.get(serialId);
                if (serial == null) {
                    continue;
                }
                OrderItemSaleOut row = new OrderItemSaleOut();
                row.setId(outItem.getId());
                row.setGoodsId(outItem.getGoodsId());
                row.setGoodsName(outItem.getGoodsName());
                row.setGoodsSpec(outItem.getGoodsSpec());
                row.setGoodsUnit(outItem.getGoodsUnit());
                row.setOrderCount(outItem.getOrderCount());
                row.setInvOutCount(outItem.getInvOutCount());
                row.setReturnCount(outItem.getReturnCount());
                row.setInventoryId(outItem.getInventoryId());
                row.setInventoryName(outItem.getInventoryName());
                row.setPrice(oldPrice);
                row.setSum(oldPrice.setScale(2, RoundingMode.HALF_UP));
                row.setSaleType(outItem.getSaleType());
                row.setSn(true);
                row.setSaleItemId(outItem.getSaleItemId());
                row.setOrderId(outItem.getOrderId());
                row.setMaterialTypes(outItem.getMaterialTypes());
                row.setSerialCodeIds(String.valueOf(serial.getId()));
                row.setSerialCodes(serial.getSerialCode());
                row.setDeliveryDate(outItem.getDeliveryDate());
                row.setTempId(outItem.getTempId());
                row.setTempPid(outItem.getTempPid());
                row.setList_serial_products(Collections.singletonList(serial));
                rows.add(row);
            }
        }
        return rows;
    }

    private InventoryItems getInventoryItem(Integer goodsId, Integer inventoryId) {
        if (goodsId == null || inventoryId == null) {
            return null;
        }
        List<InventoryItems> list = inventoryItemsService.lambdaQuery()
                .eq(InventoryItems::getGoodsId, Long.valueOf(goodsId))
                .eq(InventoryItems::getInventoryId, inventoryId)
                .list();
        return list.isEmpty() ? null : list.get(0);
    }

    private BigDecimal parseCount(String count) {
        if (StrUtil.isEmptyIfStr(count)) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(count.trim());
    }

    private String getBaseUnitName(Goods goods) {
        if (goods == null || goods.getId() == null) {
            return "";
        }
        Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
        return unit_base == null ? "" : unit_base.getName();
    }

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
     * 从出库详单中移除指定序列号(id与code同步移除)
     */
    private String[] removeSerialFromItem(OrderItemSaleOut item, Long serialId) {
        List<Long> ids = parseIds(item.getSerialCodeIds());
        List<String> codes = new ArrayList<>();
        if (!StrUtil.isEmptyIfStr(item.getSerialCodes())) {
            for (String code : item.getSerialCodes().split(",")) {
                codes.add(code.trim());
            }
        }
        int idx = ids.indexOf(serialId);
        if (idx >= 0) {
            ids.remove(idx);
            if (idx < codes.size()) {
                codes.remove(idx);
            }
        }
        String idStr = ids.stream().map(String::valueOf).collect(Collectors.joining(","));
        String codeStr = String.join(",", codes);
        return new String[]{idStr, codeStr};
    }

    private OrderItemSale buildNewSaleItem(OrderItemSale old, Goods goods, BigDecimal price, BigDecimal sum) {
        OrderItemSale item = new OrderItemSale();
        item.setGoodsId(goods.getId());
        item.setGoodsName(goods.getName());
        item.setGoodsSpec(goods.getSpec());
        item.setGoodsUnit(getBaseUnitName(goods));
        item.setMultiUnit(goods.isMultiUnit());
        item.setOutInvClosed(old.isOutInvClosed());
        item.setOrderCount(BigDecimal.ONE);
        item.setOutInvTotalCount(BigDecimal.ONE);
        item.setReturnCount(BigDecimal.ZERO);
        item.setSaleType(goods.getSaleType());
        item.setEnterpriseId(old.getEnterpriseId());
        item.setMdId(old.getMdId());
        item.setCustomerId(old.getCustomerId());
        item.setCustomerName(old.getCustomerName());
        item.setSettleCustomerId(old.getSettleCustomerId());
        item.setSettleCustomerName(old.getSettleCustomerName());
        item.setPrice(price);
        item.setItemSum(sum);
        item.setOrderId(old.getOrderId());
        item.setSn(true);
        item.setDeliveryDate(old.getDeliveryDate());
        item.setTempPid(old.getTempPid());
        item.setTempId(old.getTempId());
        item.setCustTypeId(old.getCustTypeId());
        item.setMaterialTypes(goods.getMaterialTypes());
        if (goods.getPid() != null) {
            Goods goods_spu = goodsService.getById(goods.getPid());
            if (goods_spu != null) {
                item.setSpuId(goods_spu.getId());
                item.setSpuName(goods_spu.getName());
            }
        }
        return item;
    }

    private OrderItemSaleOut buildNewOutItem(OrderItemSaleOut old, ExchangeRowCtx ctx,
                                             Long newSaleItemId, BigDecimal inventoryCount, BigDecimal jyCount) {
        OrderItemSaleOut item = new OrderItemSaleOut();
        item.setGoodsId(ctx.newGoods.getId());
        item.setGoodsName(ctx.newGoods.getName());
        item.setGoodsSpec(ctx.newGoods.getSpec());
        item.setGoodsUnit(getBaseUnitName(ctx.newGoods));
        item.setOrderCount(BigDecimal.ONE);
        item.setInvOutCount(BigDecimal.ONE);
        item.setReturnCount(BigDecimal.ZERO);
        item.setSum(ctx.newSum);
        item.setPrice(ctx.newPrice);
        item.setInventoryId(ctx.newInventory.getId());
        item.setInventoryName(ctx.newInventory.getInventoryName());
        item.setInventoryCount(inventoryCount);
        item.setJyCount(jyCount);
        item.setSaleItemId(newSaleItemId);
        item.setOrderId(old.getOrderId());
        item.setMaterialTypes(ctx.newGoods.getMaterialTypes());
        item.setSn(true);
        item.setSerialCodes(ctx.newSerial.getSerialCode());
        item.setSerialCodeIds(String.valueOf(ctx.newSerial.getId()));
        item.setTempPid(old.getTempPid());
        item.setTempId(old.getTempId());
        item.setSaleType(ctx.newGoods.getSaleType());
        item.setDeliveryDate(old.getDeliveryDate());
        return item;
    }

    /**
     * 重算出库单头金额/数量
     */
    private void recalcOutOrderTotal(Long outOrderId) {
        List<OrderItemSaleOut> items = orderItemSaleinvoutService.lambdaQuery()
                .eq(OrderItemSaleOut::getOrderId, outOrderId).list();
        BigDecimal sum = BigDecimal.ZERO;
        BigDecimal count = BigDecimal.ZERO;
        for (OrderItemSaleOut item : items) {
            if (item.getSum() != null) {
                sum = sum.add(item.getSum());
            }
            boolean isAttach = item.getMaterialTypes() != null
                    && item.getMaterialTypes().contains(MaterialTypes.SALE_ATTACH + "");
            if (!isAttach && item.getInvOutCount() != null) {
                count = count.add(item.getInvOutCount());
            }
        }
        ordersSaleOutinvService.lambdaUpdate()
                .set(OrdersSaleOutinv::getSum, sum)
                .set(OrdersSaleOutinv::getCount, count)
                .set(OrdersSaleOutinv::getCountTotal, (long) items.size())
                .eq(OrdersSaleOutinv::getId, outOrderId)
                .update();
    }

    /**
     * 重算销售订单头金额/数量(产成品/半成品/赠品口径与原创建订单一致)
     */
    private void recalcSaleOrderTotal(Long saleOrderId) {
        List<OrderItemSale> items = orderItemSaleService.lambdaQuery()
                .eq(OrderItemSale::getOrderId, saleOrderId).list();
        BigDecimal sum = BigDecimal.ZERO;
        BigDecimal countCcp = BigDecimal.ZERO;
        BigDecimal countBcp = BigDecimal.ZERO;
        BigDecimal countGift = BigDecimal.ZERO;
        for (OrderItemSale item : items) {
            if (item.getItemSum() != null) {
                sum = sum.add(item.getItemSum());
            }
            BigDecimal orderCount = item.getOrderCount() == null ? BigDecimal.ZERO : item.getOrderCount();
            if (item.getSaleType() != null && item.getSaleType() == SaleTypes.CCP) {
                countCcp = countCcp.add(orderCount);
            } else if (item.getSaleType() != null && item.getSaleType() == SaleTypes.BCP) {
                countBcp = countBcp.add(orderCount);
            } else if (item.getSaleType() != null && item.getSaleType() == SaleTypes.GIFT) {
                countGift = countGift.add(orderCount);
            }
        }
        ordersSaleService.lambdaUpdate()
                .set(OrdersSale::getSum, sum)
                .set(OrdersSale::getCount, countCcp)
                .set(OrdersSale::getCountBcp, countBcp)
                .set(OrdersSale::getCountGift, countGift)
                .set(OrdersSale::getCountTotal, (long) items.size())
                .eq(OrdersSale::getId, saleOrderId)
                .update();
    }

    private static class ExchangeRowCtx {
        OrderItemSaleOut outItem;
        OrderItemSale saleItem;
        TaskSerialProduct oldSerial;
        TaskSerialProduct newSerial;
        Goods newGoods;
        Inventory newInventory;
        Inventory oldInventory;
        BigDecimal newPrice;
        BigDecimal newSum;
        BigDecimal oldPrice;
        BigDecimal oldSum;
        boolean splitOut;
        boolean splitSale;
    }
}
