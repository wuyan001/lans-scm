package com.lans.scm.controller.sale;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.common.LendOrderState;
import com.lans.scm.service.*;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 借出单
 * 说明:
 * 1.仓库在借出详单上按行选择,货品只能从该行仓库有库存的货品中选择
 * 2.借出时库存减少并写流水(InventoryFlowType.LENDCHUKU),序列产品置为不可用
 * 3.归还为一次性全量归还,各明细默认回归各自原借出仓库不可更改,库存增加并写流水(InventoryFlowType.LENDRUKU),序列产品恢复可用
 * 4.所有借出相关接口都在此controller中,不改动原有销售相关接口
 */
@RestController
@RequestMapping("/lend")
public class LendOrderController {
    @Autowired
    LendOrderService lendOrderService;
    @Autowired
    LendOrderItemService lendOrderItemService;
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
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    CustomerService customerService;

    /**
     * 借出单列表---分页
     * goodsName/serialCode:按明细连表搜索,两个条件须命中同一条明细
     */
    @GetMapping("/list")
    public Result list(int currentPage, int pageSize, String custName, Integer state,
                       LocalDate startDate, LocalDate endDate, String goodsName, String serialCode) {
        int enterpriseId = LansTools.getEnterPriseId();
        LambdaQueryWrapper<LendOrder> wrapper = new LambdaQueryWrapper<LendOrder>()
                .eq(LendOrder::getEnterpriseId, enterpriseId);
        if (startDate != null && endDate != null) {
            wrapper.between(LendOrder::getCreateTime, startDate, endDate.plusDays(1));
        }
        if (!StrUtil.isEmptyIfStr(custName)) {
            wrapper.like(LendOrder::getCustomerName, custName);
        }
        if (state != null) {
            wrapper.eq(LendOrder::getState, state);
        }
        if (!StrUtil.isEmptyIfStr(goodsName) || !StrUtil.isEmptyIfStr(serialCode)) {
            StringBuilder sql = new StringBuilder("select 1 from order_item_lend i where i.orderId = orders_lend.id")
                    .append(" and i.enterpriseId = {0}");
            List<Object> list_params = new ArrayList<>();
            list_params.add(enterpriseId);
            if (!StrUtil.isEmptyIfStr(goodsName)) {
                sql.append(" and i.goodsName like CONCAT('%', {").append(list_params.size()).append("}, '%')");
                list_params.add(goodsName);
            }
            if (!StrUtil.isEmptyIfStr(serialCode)) {
                sql.append(" and i.serialCodes like CONCAT('%', {").append(list_params.size()).append("}, '%')");
                list_params.add(serialCode);
            }
            wrapper.exists(sql.toString(), list_params.toArray());
        }
        wrapper.orderByDesc(LendOrder::getCreateTime);
        Page<LendOrder> page = lendOrderService.page(new Page<>(currentPage, pageSize), wrapper);
        return Result.success(page);
    }

    /**
     * 可选的仓库---配送中心与加工中心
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
     * 某个仓库中有库存的货品---借出时只能从有数量的货品中选择
     */
    @GetMapping("/listInventoryGoods")
    public Result listInventoryGoods(Integer inventoryId, String goodsName) {
        int enterpriseId = LansTools.getEnterPriseId();
        if (inventoryId == null) {
            return Result.error("请选择借出仓库");
        }
        Inventory inventory = inventoryService.getById(inventoryId);
        if (inventory == null || inventory.getEnterpriseId() != enterpriseId) {
            return Result.error("借出仓库不存在");
        }
        List<InventoryItems> list_items = inventoryItemsService.lambdaQuery()
                .eq(InventoryItems::getInventoryId, inventoryId)
                .eq(InventoryItems::getEnterpriseId, enterpriseId)
                .list();
        List<InventoryItems> list_result = new ArrayList<>();
        for (InventoryItems item : list_items) {
            //库存量大于0才允许借出
            if (new BigDecimal(StrUtil.isEmptyIfStr(item.getCount()) ? "0" : item.getCount())
                    .compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            Goods goods = goodsService.getById(item.getGoodsId());
            if (goods == null) {
                continue;
            }
            if (!StrUtil.isEmptyIfStr(goodsName) && !goods.getName().contains(goodsName)) {
                continue;
            }
            item.setGoods(goods);
            item.setGoodsName(goods.getName());
            item.setGoodsSpec(goods.getSpec());
            item.setGoodsUnit(getBaseUnitName(goods));
            list_result.add(item);
        }
        return Result.success(list_result);
    }

    /**
     * 某个仓库中某个货品可用的序列号
     */
    @GetMapping("/listCanUseSerialCode")
    public Result listCanUseSerialCode(Integer goodsId, Integer inventoryId) {
        if (goodsId == null || inventoryId == null) {
            return Result.success(new ArrayList<TaskSerialProduct>());
        }
        List<TaskSerialProduct> list = taskSerialProductService.lambdaQuery()
                .eq(TaskSerialProduct::getEnterpriseId, LansTools.getEnterPriseId())
                .eq(TaskSerialProduct::getGoodsId, Long.valueOf(goodsId))
                .eq(TaskSerialProduct::isCanuse, true)
                .eq(TaskSerialProduct::getInventoryId, inventoryId)
                .orderByAsc(TaskSerialProduct::getSerialCode)
                .list();
        return Result.success(list);
    }

    /**
     * 创建借出单---库存减少 + 写流水 + 序列号置为不可用
     * 仓库取每一行明细上选择的仓库
     */
    @PostMapping("/create")
    @Transactional(rollbackFor = Exception.class)
    public Result create(@RequestBody LendOrder order) {
        int enterpriseId = LansTools.getEnterPriseId();
        if (order.getCustomerId() == null) {
            return Result.error("请选择客户");
        }
        Customer customer = customerService.getById(order.getCustomerId());
        if (customer == null || !Objects.equals(customer.getEnterpriseId(), enterpriseId)) {
            return Result.error("客户不存在");
        }
        if (StrUtil.isEmptyIfStr(order.getPs())) {
            return Result.error("请填写备注");
        }
        if (order.getExpectedReturnTime() == null) {
            return Result.error("请设置预计归还时间");
        }
        List<LendOrderItem> list_submit = order.getList_items();
        if (list_submit == null || list_submit.isEmpty()) {
            return Result.error("请选择需要借出的货品");
        }

        //===== 第一遍:全量校验---此阶段不写库 =====
        Map<Integer, Goods> map_goods = new HashMap<>();
        Map<Integer, InventoryItems> map_inventory_item = new HashMap<>();
        Map<Integer, Inventory> map_inventory = new HashMap<>();
        Set<Integer> set_goodsIds = new HashSet<>();
        Map<Integer, List<Long>> map_serial_ids = new HashMap<>();
        for (LendOrderItem item : list_submit) {
            if (item.getGoodsId() == null) {
                return Result.error("借出货品不能为空");
            }
            if (item.getInventoryId() == null) {
                return Result.error("请选择货品所在仓库");
            }
            //仓库取行上选择的仓库
            Inventory inventory = map_inventory.get(item.getInventoryId());
            if (inventory == null) {
                inventory = inventoryService.getById(item.getInventoryId());
                if (inventory == null || inventory.getEnterpriseId() != enterpriseId) {
                    return Result.error("借出仓库不存在");
                }
                map_inventory.put(inventory.getId(), inventory);
            }
            Goods goods = goodsService.getById(item.getGoodsId());
            if (goods == null || goods.getEnterpriseId() != enterpriseId) {
                return Result.error("借出货品不存在");
            }
            if (!set_goodsIds.add(goods.getId())) {
                return Result.error("[" + goods.getName() + "]重复选择,请合并数量");
            }
            if (item.getCount() == null || item.getCount().compareTo(BigDecimal.ZERO) <= 0) {
                return Result.error("[" + goods.getName() + "]借出数量必须大于0");
            }
            if (item.getPrice() == null || item.getPrice().compareTo(BigDecimal.ZERO) < 0) {
                return Result.error("[" + goods.getName() + "]请填写单价");
            }
            InventoryItems inventoryItem = inventoryItemsService.getByInventoryIdAndGoodsId(inventory.getId(), Long.valueOf(goods.getId()));
            if (inventoryItem == null) {
                return Result.error("[" + goods.getName() + "]在[" + inventory.getInventoryName() + "]中没有库存");
            }
            BigDecimal storeCount = new BigDecimal(StrUtil.isEmptyIfStr(inventoryItem.getCount()) ? "0" : inventoryItem.getCount());
            if (storeCount.compareTo(item.getCount()) < 0) {
                return Result.error("[" + goods.getName() + "]库存不足,现存" + storeCount.stripTrailingZeros().toPlainString());
            }
            map_goods.put(goods.getId(), goods);
            map_inventory_item.put(goods.getId(), inventoryItem);

            //序列号校验---按行仓库校验
            if (goods.isSn()) {
                List<Long> list_ids = item.getList_serial_product_ids();
                if (list_ids == null || list_ids.isEmpty()) {
                    return Result.error("[" + goods.getName() + "]请选择借出的序列号");
                }
                if (list_ids.size() != list_ids.stream().distinct().count()) {
                    return Result.error("[" + goods.getName() + "]序列号重复");
                }
                if (new BigDecimal(list_ids.size()).compareTo(item.getCount()) != 0) {
                    return Result.error("[" + goods.getName() + "]序列号数量与借出数量不一致");
                }
                List<TaskSerialProduct> list_serials = taskSerialProductService.listByIds(list_ids);
                if (list_serials.size() != list_ids.size()) {
                    return Result.error("[" + goods.getName() + "]序列号不存在");
                }
                for (TaskSerialProduct serial : list_serials) {
                    if (!serial.isCanuse()) {
                        return Result.error("序列号" + serial.getSerialCode() + "不可用");
                    }
                    if (!Objects.equals(serial.getGoodsId(), Long.valueOf(goods.getId()))) {
                        return Result.error("序列号" + serial.getSerialCode() + "不属于该货品");
                    }
                    if (!Objects.equals(serial.getInventoryId(), inventory.getId())) {
                        return Result.error("序列号" + serial.getSerialCode() + "不属于该仓库");
                    }
                    if (!Objects.equals(serial.getEnterpriseId(), enterpriseId)) {
                        return Result.error("序列号" + serial.getSerialCode() + "不属于当前企业");
                    }
                }
                map_serial_ids.put(goods.getId(), list_ids);
            }
        }

        //===== 第二遍:统一写库 =====
        //1.借出单---单头不再记录仓库
        LendOrder lendOrder = new LendOrder();
        lendOrder.setCode("JC" + DateUtils.get_hms());
        lendOrder.setCustomerId(customer.getId());
        lendOrder.setCustomerName(customer.getName());
        //联系人/电话:默认带出客户信息,允许在借出单上修改,只落到借出单,不回写客户表
        lendOrder.setLinkman(StrUtil.isEmptyIfStr(order.getLinkman()) ? customer.getLinkman() : order.getLinkman());
        lendOrder.setLinkphone(StrUtil.isEmptyIfStr(order.getLinkphone()) ? customer.getMobile() : order.getLinkphone());
        lendOrder.setExpectedReturnTime(order.getExpectedReturnTime());
        lendOrder.setCount(BigDecimal.ZERO);
        lendOrder.setSum(BigDecimal.ZERO);
        lendOrder.setState(LendOrderState.NOT_RETURN);
        lendOrder.setPs(order.getPs());
        lendOrder.setEnterpriseId(enterpriseId);
        lendOrderService.save(lendOrder);

        BigDecimal total_count = BigDecimal.ZERO;
        BigDecimal total_sum = BigDecimal.ZERO;
        for (LendOrderItem item : list_submit) {
            Goods goods = map_goods.get(item.getGoodsId());
            Inventory inventory = map_inventory.get(item.getInventoryId());
            BigDecimal item_sum = item.getPrice().multiply(item.getCount()).setScale(2, RoundingMode.HALF_UP);

            //2.借出详单---仓库取行上选择的仓库
            LendOrderItem lendItem = new LendOrderItem();
            lendItem.setOrderId(lendOrder.getId());
            lendItem.setGoodsId(goods.getId());
            lendItem.setGoodsName(goods.getName());
            lendItem.setGoodsSpec(goods.getSpec());
            lendItem.setGoodsUnit(getBaseUnitName(goods));
            lendItem.setSn(goods.isSn());
            lendItem.setPrice(item.getPrice());
            lendItem.setCount(item.getCount());
            lendItem.setSum(item_sum);
            lendItem.setInventoryId(inventory.getId());
            lendItem.setInventoryName(inventory.getInventoryName());
            lendItem.setEnterpriseId(enterpriseId);
            List<Long> list_serial_ids = map_serial_ids.get(goods.getId());
            if (list_serial_ids != null && !list_serial_ids.isEmpty()) {
                lendItem.setSerialCodeIds(list_serial_ids.stream().map(String::valueOf).collect(Collectors.joining(",")));
                lendItem.setSerialCodes(taskSerialProductService.listByIds(list_serial_ids).stream()
                        .map(TaskSerialProduct::getSerialCode).collect(Collectors.joining(",")));
            }
            lendOrderItemService.save(lendItem);

            total_count = total_count.add(item.getCount());
            total_sum = total_sum.add(item_sum);

            //3.库存减少---传入更新之前的库存,流水内部自己计算借出后的数量
            InventoryItems inventoryItem = map_inventory_item.get(goods.getId());
            BigDecimal count_remain = new BigDecimal(inventoryItem.getCount()).subtract(item.getCount());
            inventoryItemsService.lambdaUpdate()
                    .set(InventoryItems::getCount, count_remain.toPlainString())
                    .eq(InventoryItems::getId, inventoryItem.getId())
                    .update();
            inventoryFlowService.saveByLendOutItem(lendOrder, lendItem, inventoryItem);

            //4.序列号置为不可用
            if (list_serial_ids != null && !list_serial_ids.isEmpty()) {
                taskSerialProductService.lambdaUpdate()
                        .set(TaskSerialProduct::isCanuse, false)
                        .in(TaskSerialProduct::getId, list_serial_ids)
                        .update();
            }
        }

        //5.回写借出单合计
        lendOrderService.lambdaUpdate()
                .set(LendOrder::getCount, total_count)
                .set(LendOrder::getSum, total_sum)
                .eq(LendOrder::getId, lendOrder.getId())
                .update();

        return Result.success(lendOrder.getId());
    }

    /**
     * 借出单详情---含明细与序列号
     */
    @GetMapping("/getDetail")
    public Result getDetail(long id) {
        LendOrder order = lendOrderService.getById(id);
        if (order == null || !Objects.equals(order.getEnterpriseId(), LansTools.getEnterPriseId())) {
            return Result.error("借出单不存在");
        }
        List<LendOrderItem> list_items = lendOrderItemService.lambdaQuery()
                .eq(LendOrderItem::getOrderId, id).list();
        for (LendOrderItem item : list_items) {
            if (!StrUtil.isEmptyIfStr(item.getSerialCodeIds())) {
                List<Long> list_ids = parseIds(item.getSerialCodeIds());
                if (!list_ids.isEmpty()) {
                    item.setList_serial_products(taskSerialProductService.listByIds(list_ids));
                }
            }
        }
        order.setList_items(list_items);
        return Result.success(order);
    }

    /**
     * 归还---一次性全量归还,各明细默认回归各自原借出仓库,库存增加 + 写流水 + 序列号恢复可用
     */
    @PostMapping("/return")
    @Transactional(rollbackFor = Exception.class)
    public Result returnOrder(@RequestBody LendOrder req) {
        int enterpriseId = LansTools.getEnterPriseId();
        if (req.getId() == null) {
            return Result.error("借出单id不能为空");
        }
        LendOrder order = lendOrderService.getById(req.getId());
        if (order == null || !Objects.equals(order.getEnterpriseId(), enterpriseId)) {
            return Result.error("借出单不存在");
        }
        if (Objects.equals(order.getState(), LendOrderState.RETURNED)) {
            return Result.error("该借出单已归还,不能重复归还");
        }
        List<LendOrderItem> list_items = lendOrderItemService.lambdaQuery()
                .eq(LendOrderItem::getOrderId, order.getId()).list();
        if (list_items.isEmpty()) {
            return Result.error("该借出单没有明细,无法归还");
        }
        //归还默认回归各明细的原借出仓库,不支持更改---先全量校验仓库
        Map<Integer, Inventory> map_inventory = new HashMap<>();
        for (LendOrderItem item : list_items) {
            if (item.getInventoryId() == null) {
                return Result.error("[" + item.getGoodsName() + "]缺少原借出仓库,无法归还");
            }
            if (!map_inventory.containsKey(item.getInventoryId())) {
                Inventory inventory = inventoryService.getById(item.getInventoryId());
                if (inventory == null) {
                    return Result.error("[" + item.getGoodsName() + "]原借出仓库不存在,无法归还");
                }
                map_inventory.put(inventory.getId(), inventory);
            }
        }

        for (LendOrderItem item : list_items) {
            Inventory inventory = map_inventory.get(item.getInventoryId());
            //1.库存增加---回到该行原借出仓库
            InventoryItems inventoryItem = inventoryItemsService.getByInventoryIdAndGoodsId(inventory.getId(), Long.valueOf(item.getGoodsId()));
            if (inventoryItem == null) { //仓库中没有该货品
                inventoryItem = new InventoryItems();
                inventoryItem.setGoodsId(Long.valueOf(item.getGoodsId()));
                inventoryItem.setInventoryId(inventory.getId());
                inventoryItem.setDeptId(inventory.getDeptId());
                inventoryItem.setCount("0");
                inventoryItem.setCostPrice("0");
                inventoryItem.setEnterpriseId(enterpriseId);
                inventoryItemsService.save(inventoryItem);
            } else {
                BigDecimal count_remain = new BigDecimal(StrUtil.isEmptyIfStr(inventoryItem.getCount()) ? "0" : inventoryItem.getCount())
                        .add(item.getCount());
                inventoryItemsService.lambdaUpdate()
                        .set(InventoryItems::getCount, count_remain.toPlainString())
                        .eq(InventoryItems::getId, inventoryItem.getId())
                        .update();
            }
            //2.写流水---传入更新之前的库存,流水内部自己计算归还后的数量
            inventoryFlowService.saveByLendReturnItem(order, item, inventoryItem);

            //3.序列号恢复可用---归还回该行原借出仓库
            if (item.isSn() && !StrUtil.isEmptyIfStr(item.getSerialCodeIds())) {
                List<Long> list_ids = parseIds(item.getSerialCodeIds());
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

        //4.回写借出单归还信息---归还备注单独存 returnPs,不覆盖借出备注 ps
        order.setState(LendOrderState.RETURNED);
        order.setReturnTime(new Date());
        order.setReturnPs(req.getReturnPs());
        lendOrderService.updateById(order);

        return Result.success();
    }

    /**
     * 取货品的基础单位名称
     * Goods.unit_base 是非表字段,getById 不会填充,必须按 goods_unit 表查基础单位
     */
    private String getBaseUnitName(Goods goods) {
        if (goods == null || goods.getId() == null) {
            return "";
        }
        Unit unit_base = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
        return unit_base == null ? "" : unit_base.getName();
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
}
