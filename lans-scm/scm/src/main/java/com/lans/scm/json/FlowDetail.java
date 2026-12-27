package com.lans.scm.json;

import com.lans.scm.bean.*;
import lombok.Data;

import java.util.List;

/**
 * 库存流水详情
 * 只承载流水以及其直接关联的实体，不做数量计算与汇总；
 * 未命中的关联直接为 null
 */
@Data
public class FlowDetail {
    /**
     * 库存流水id
     */
    private Long flowId;

    /**
     * 库存流水类型，沿用 InventoryFlow.type
     */
    private Integer type;

    /**
     * 销售出库对应的原销售订单
     */
    private OrdersSale saleOrder;

    /**
     * 生产领料出库对应的生产任务
     */
    private Task task;

    /**
     * 生产领料出库对应的生产计划（独立需求）
     */
    private Pretask pretask;

    /**
     * 当前流水对应的生产入库单
     */
    private TaskScRk taskScRk;

    /**
     * 生产领料出库对应的主生产计划
     */
    private Pretaskmain pretaskmain;

    /**
     * 销售退货对应的退货单
     */
    private OrdersSaleReturn saleReturn;

    /**
     * 借出出库/借出归还入库对应的借出单
     */
    private LendOrder lendOrder;

    /**
     * 借出出库/借出归还入库对应的借出详单（仓库在行上）
     */
    private LendOrderItem lendItem;

    /**
     * 领料出库对应的领料单
     */
    private OrdersPick pickOrder;

    /**
     * 领料出库对应的领料详单
     */
    private OrderItemPick pickItem;

    /**
     * 领料退料入库对应的退料记录
     */
    private OrderItemPickReturn pickReturn;

    /**
     * 换货退回入库/换货出库对应的换货单
     */
    private OrdersExchange exchangeOrder;

    /**
     * 换货退回入库/换货出库对应的换货详单（含原/新货品与序列号）
     */
    private OrderItemExchange exchangeItem;

    /**
     * 序列产品
     */
    private List<TaskSerialProduct> list_taskSerialProduct;

    private  String warnInfo;
}
