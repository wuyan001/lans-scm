package com.lans.scm.servicedesk;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.ServiceOrder;

import java.time.LocalDate;

/**
 * 列表视图。列表和各视图计数用同一份条件
 */
public enum ServiceOrderScope {
    MINE,
    ALL,
    SHIP_OVERDUE,
    RETURN_TRANSIT,
    CLOSED;

    public void apply(LambdaQueryWrapper<ServiceOrder> wrapper, ServiceActor actor, LocalDate today) {
        switch (this) {
            case MINE -> wrapper.eq(ServiceOrder::getAssigneeId, actor.userId())
                    .notIn(ServiceOrder::getStatus, ServiceOrderStatus.CLOSED, ServiceOrderStatus.VOIDED);
            case SHIP_OVERDUE -> wrapper.eq(ServiceOrder::getStatus, ServiceOrderStatus.PROCESSING)
                    .lt(ServiceOrder::getShipDueDate, today)
                    .isNull(ServiceOrder::getShippedTime);
            case RETURN_TRANSIT -> wrapper.eq(ServiceOrder::getStatus, ServiceOrderStatus.PROCESSING)
                    .eq(ServiceOrder::getReturnNode, ServiceReturnNode.TRANSIT);
            case CLOSED -> wrapper.eq(ServiceOrder::getStatus, ServiceOrderStatus.CLOSED);
            case ALL -> {
            }
        }
    }
}
