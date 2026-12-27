package com.lans.scm.controller.mdview;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.service.DeptService;
import com.lans.scm.service.GoodsService;
import com.lans.scm.service.GoodsUnitService;
import com.lans.scm.service.InventoryItemsService;
import com.lans.scm.service.OrderItemPickReturnService;
import com.lans.scm.service.OrderItemPickService;
import com.lans.scm.service.OrdersPickService;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("mdview/pick")
public class MdPickController {
    @Autowired
    OrdersPickService ordersPickService;
    @Autowired
    DeptService deptService;
    @Autowired
    OrderItemPickService orderItemPickService;
    @Autowired
    OrderItemPickReturnService orderItemPickReturnService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;


    //获取领料单据
    @GetMapping("/getPickOrders")
    public Result getPickOrders(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                                 @RequestParam(name = "pageSize", defaultValue = "10") Long pageSize,
                                 @DateTimeFormat(pattern = "yyyy-MM-dd") String startTime,
                                 @DateTimeFormat(pattern = "yyyy-MM-dd") String endTime,
                                 String orderCode) {

        //厨师长
        User user = LansTools.getUser();
        //要使用倒序
        QueryWrapper<OrdersPick> queryWrapper = new QueryWrapper<OrdersPick>()
                .eq("mdId", user.getMdId())
                .orderByDesc("id");

        if (ObjectUtil.isNotEmpty(startTime) && ObjectUtil.isNotEmpty(endTime)) {
            //格式化时间
            if (!startTime.contains(" ")) {
                startTime = startTime + " 00:00:00";
            }
            if (!endTime.contains(" ")) {
                endTime = endTime + " 23:59:59";
            }

            if (startTime.equals(endTime)) {
                queryWrapper.like("createTime", startTime); //包含即可
            } else {
                queryWrapper.ge("createTime", startTime);
                queryWrapper.le("createTime", endTime);
            }
        }


        if (ObjectUtil.isNotEmpty(orderCode)) {
            queryWrapper.like("code", orderCode);
        }
        Page<OrdersPick> page = ordersPickService.page(new Page<>(currentPage, pageSize), queryWrapper);
        return Result.success(page);
    }

    @GetMapping("/getOrderByIdWithStoreCount")
    public Result getOrderByIdWithStoreCount(int orderId) {
        OrdersPick order = ordersPickService.getById(orderId);
        if (order == null) {
            return Result.error("领料单不存在");
        }
        Dept dept_md = deptService.getById(order.getMdId());
        order.setMdName(dept_md == null ? "" : dept_md.getDeptName());
        //需要门店地址
        order.setAddress(dept_md == null ? "" : dept_md.getAddress());
        List<OrderItemPick> items = orderItemPickService.list(new QueryWrapper<OrderItemPick>().eq("orderId", orderId));
        order.setList_items(items);

        //如果没有完成出库--那么就获取门店仓库的库存量
        if (order.getOrderChukuId() == null) {
            for (OrderItemPick item : items) {
                InventoryItems inventoryItems = inventoryItemsService.getByGoodsId2(item.getGoodsId(), order.getMdId().intValue());
                item.setInventoryItems(inventoryItems);
                item.setStoreCount(inventoryItems == null ? "0" : inventoryItems.getCount());
            }

        } else {
            //已经出库--回填累计退料量与当前可退料量(口径与getPickReturnInfo一致)
            for (OrderItemPick item : items) {
                if (item.getReturnCount() == null || item.getReturnCount().trim().isEmpty()) {
                    item.setReturnCount("0");
                }
                BigDecimal actual = parseDecimal(item.getActualCount());
                BigDecimal returned = parseDecimal(item.getReturnCount());
                BigDecimal canReturn = actual.subtract(returned);
                if (canReturn.compareTo(BigDecimal.ZERO) < 0) {
                    canReturn = BigDecimal.ZERO;
                }
                item.setCanReturnCount(canReturn.stripTrailingZeros().toPlainString());
            }
        }
        return Result.success(order);
    }

    /**
     * 删除领料单---已出库的不允许删除
     */
    @GetMapping("/delById")
    @Transactional(rollbackFor = Exception.class)
    public Result delById(Long orderId) {
        if (orderId == null) {
            return Result.error("领料单id不能为空");
        }
        OrdersPick order = ordersPickService.getById(orderId);
        if (order == null) {
            return Result.error("领料单不存在");
        }
        if (order.getOrderChukuId() != null) {
            return Result.error("该领料单已经出库，无法删除");
        }
        orderItemPickService.remove(new QueryWrapper<OrderItemPick>().eq("orderId", orderId));
        ordersPickService.removeById(orderId);
        return Result.success();
    }

    /**
     * 退料页数据---已出库的领料单可退料
     */
    @GetMapping("/getPickReturnInfo")
    public Result getPickReturnInfo(Long orderId) {
        if (orderId == null) {
            return Result.error("领料单id不能为空");
        }
        OrdersPick order = ordersPickService.getById(orderId);
        if (order == null) {
            return Result.error("领料单不存在");
        }
        if (order.getOrderChukuId() == null) {
            return Result.error("该领料单未出库，无法退料");
        }
        Dept dept_md = deptService.getById(order.getMdId());
        order.setMdName(dept_md == null ? "" : dept_md.getDeptName());
        List<OrderItemPick> items = orderItemPickService.list(new QueryWrapper<OrderItemPick>().eq("orderId", orderId));
        for (OrderItemPick item : items) {
            if (item.getReturnCount() == null || item.getReturnCount().trim().isEmpty()) {
                item.setReturnCount("0");
            }
            BigDecimal actual = parseDecimal(item.getActualCount());
            BigDecimal returned = parseDecimal(item.getReturnCount());
            BigDecimal canReturn = actual.subtract(returned);
            if (canReturn.compareTo(BigDecimal.ZERO) < 0) {
                canReturn = BigDecimal.ZERO;
            }
            item.setCanReturnCount(canReturn.stripTrailingZeros().toPlainString());
        }
        order.setList_items(items);
        return Result.success(order);
    }

    /**
     * 退料记录列表---详情弹窗查看历史
     */
    @GetMapping("/listPickReturn")
    public Result listPickReturn(Long orderItemId) {
        if (orderItemId == null) {
            return Result.error("领料详单id不能为空");
        }
        List<OrderItemPickReturn> list = orderItemPickReturnService.lambdaQuery()
                .eq(OrderItemPickReturn::getOrderItemId, orderItemId)
                .orderByDesc(OrderItemPickReturn::getCreateTime)
                .orderByDesc(OrderItemPickReturn::getId)
                .list();
        return Result.success(list);
    }

    /**
     * 提交退料---落退料记录、累加累计退料量、库存加回并写流水
     */
    @PostMapping("/savePickReturn")
    @Transactional(rollbackFor = Exception.class)
    public Result savePickReturn(@RequestBody OrderItemPickReturn param) {
        //===== 第一遍:全量校验---此阶段不写库 =====
        if (param == null || param.getOrderItemId() == null) {
            return Result.error("领料详单id不能为空");
        }
        if (param.getCount() == null || param.getCount().trim().isEmpty()) {
            return Result.error("退料数量不能为空");
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(param.getCount().trim());
        } catch (NumberFormatException e) {
            return Result.error("退料数量格式不正确");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return Result.error("退料数量必须大于0");
        }
        if (param.getPs() != null && param.getPs().length() > 255) {
            return Result.error("备注长度不能超过255个字符");
        }
        OrderItemPick item = orderItemPickService.getById(param.getOrderItemId());
        if (item == null) {
            return Result.error("领料详单不存在");
        }
        OrdersPick order = ordersPickService.getById(item.getOrderId());
        if (order == null) {
            return Result.error("领料单不存在");
        }
        if (order.getOrderChukuId() == null) {
            return Result.error("该领料单未出库，无法退料");
        }
        BigDecimal actual = parseDecimal(item.getActualCount());
        BigDecimal returned = parseDecimal(item.getReturnCount());
        BigDecimal canReturn = actual.subtract(returned);
        if (amount.compareTo(canReturn) > 0) {
            return Result.error("退料数量不能大于当前可退料量");
        }
        if (item.getMdId() == null || inventoryItemsService.getByGoodsId2(item.getGoodsId(), item.getMdId()) == null) {
            return Result.error("仓库中没有找到:" + item.getGoodsName() + ",无法退料");
        }

        //===== 第二遍:统一写库 =====
        //1.退料记录---createTime/createBy自动填充
        OrderItemPickReturn record = new OrderItemPickReturn();
        record.setOrderId(item.getOrderId());
        record.setOrderItemId(item.getId());
        record.setGoodsId(item.getGoodsId());
        record.setGoodsName(item.getGoodsName());
        record.setGoodsSpec(item.getGoodsSpec());
        record.setGoodsCode(item.getGoodsCode());
        record.setUnit(item.getUnit());
        record.setCount(amount.stripTrailingZeros().toPlainString());
        record.setPs(param.getPs());
        record.setMdId(item.getMdId());
        record.setEnterpriseId(item.getEnterpriseId());
        orderItemPickReturnService.save(record);

        //2.累计退料量---不改updateTime,避免耗用分析按期间取领用量时单据漂移
        orderItemPickService.lambdaUpdate()
                .eq(OrderItemPick::getId, item.getId())
                .set(OrderItemPick::getReturnCount, returned.add(amount).stripTrailingZeros().toPlainString())
                .update();

        //3.库存加回与流水
        try {
            inventoryItemsService.updateCountByMdPickReturn(record, order);
        } catch (RuntimeException e) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return Result.error(e.getMessage());
        }
        return Result.success();
    }

    /**
     * 新建领料单---单头与明细由服务端依据当前登录用户生成并校验
     */
    @PostMapping("/savePickOrder")
    @Transactional(rollbackFor = Exception.class)
    public Result savePickOrder(@RequestBody OrdersPick param) {
        //===== 第一遍:全量校验---此阶段不写库 =====
        User user = LansTools.getUser();
        if (user == null) {
            return Result.error("未登录");
        }
        Integer mdId = user.getMdId();
        if (mdId == null || mdId <= 0) {
            return Result.error("当前账号未绑定门店，无法创建领料单");
        }
        if (param == null || param.getList_items() == null || param.getList_items().isEmpty()) {
            return Result.error("请添加领料货品");
        }
        if (param.getPs() != null && param.getPs().length() > 255) {
            return Result.error("备注长度不能超过255个字符");
        }
        Set<Integer> goodsIdSet = new HashSet<>();
        List<OrderItemPick> toSave = new ArrayList<>();
        for (OrderItemPick item : param.getList_items()) {
            if (item == null || item.getGoodsId() == null) {
                return Result.error("货品不能为空");
            }
            //数量:非空、格式正确、>0、最多2位小数
            BigDecimal amount = parseDecimal(item.getOrderCount());
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                return Result.error("申请数量必须大于0");
            }
            if (amount.scale() > 2) {
                return Result.error("申请数量最多保留2位小数");
            }
            //重复货品
            if (!goodsIdSet.add(item.getGoodsId())) {
                return Result.error("货品重复，请检查明细");
            }
            Goods goods = goodsService.getById(item.getGoodsId());
            if (goods == null) {
                return Result.error("货品不存在");
            }
            //必须属于本门店仓库且非日配(与小程序领料选货口径一致)
            long storeCount = inventoryItemsService.count(new QueryWrapper<InventoryItems>()
                    .eq("deptId", mdId)
                    .eq("daycare", false)
                    .eq("goodsId", item.getGoodsId()));
            if (storeCount <= 0) {
                return Result.error("门店仓库中没有货品:" + goods.getName());
            }
            //基础单位
            GoodsUnit baseUnit = null;
            List<GoodsUnit> units = goodsUnitService.queryListUnits(goods.getId());
            if (units != null) {
                baseUnit = units.stream()
                        .filter(u -> u.getType() == GoodsUnitType.BASE.getType())
                        .findFirst()
                        .orElse(null);
            }
            if (baseUnit == null) {
                return Result.error("货品缺少基础单位:" + goods.getName());
            }
            //服务端回填展示字段
            OrderItemPick row = new OrderItemPick();
            row.setGoodsId(goods.getId());
            row.setGoodsName(goods.getName());
            row.setGoodsSpec(goods.getSpec());
            row.setGoodsCode(goods.getCode());
            row.setUnit(baseUnit.getBaseUnitName());
            row.setOrderCount(amount.stripTrailingZeros().toPlainString());
            row.setReturnCount("0");
            row.setMdId(mdId);
            row.setEnterpriseId(user.getEnterpriseId());
            toSave.add(row);
        }

        //===== 第二遍:统一写库 =====
        try {
            Dept dept = deptService.getById(mdId);
            OrdersPick order = new OrdersPick();
            order.setCode("LLX" + DateUtils.get_hms());
            order.setCount(toSave.size() + "");
            order.setUid(user.getId());
            order.setDeptId(mdId.longValue());
            order.setMdId(mdId.longValue());
            order.setDeptName(dept == null ? "" : dept.getDeptName());
            order.setEnterpriseId(user.getEnterpriseId());
            order.setPs(param.getPs());
            ordersPickService.save(order);
            for (OrderItemPick row : toSave) {
                row.setOrderId(order.getId());
                row.setUpdateTime(new Date());
                orderItemPickService.save(row);
            }
            return Result.success(order.getId());
        } catch (RuntimeException e) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return Result.error(e.getMessage());
        }
    }

    private BigDecimal parseDecimal(String value) {
        if (value == null || value.trim().isEmpty()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }


}
