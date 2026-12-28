package com.lans.scm.servicedesk;

import com.lans.scm.bean.ServiceOrder;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.lans.scm.servicedesk.ServiceAction.*;
import static com.lans.scm.servicedesk.ServiceOrderStatus.*;

/**
 * 工单状态流转表,对应技术设计第 3 节,每个动作一行。
 * 模块菜单权限(CREATE 的"有工单菜单的人")由 ServicePermissionGuard 在进入前判断。
 */
public final class ServiceOrderStateMachine {

    public enum ActorRule {
        MEMBER("有工单菜单的人"),
        ASSIGNEE("责任人"),
        ASSIGNEE_OR_ADMIN("责任人或管理员"),
        /**已关闭的工单只限管理员*/
        ASSIGNEE_OR_ADMIN_UNTIL_CLOSED("责任人或管理员（已关闭的工单只限管理员）"),
        ADMIN("管理员");

        final String label;

        ActorRule(String label) {
            this.label = label;
        }

        boolean permits(ServiceActor actor, ServiceOrder order) {
            return switch (this) {
                case MEMBER -> true;
                case ASSIGNEE -> isAssignee(actor, order);
                case ASSIGNEE_OR_ADMIN -> actor.admin() || isAssignee(actor, order);
                case ASSIGNEE_OR_ADMIN_UNTIL_CLOSED ->
                        actor.admin() || order.getStatus() != CLOSED && isAssignee(actor, order);
                case ADMIN -> actor.admin();
            };
        }

        private static boolean isAssignee(ServiceActor actor, ServiceOrder order) {
            return order.getAssigneeId() != null && order.getAssigneeId() == actor.userId();
        }
    }

    /**
     * 物流等附加条件
     */
    public enum Precondition {
        NONE,
        NOTHING_OPEN,
        MEASURE_CHOSEN_AND_NOTHING_OPEN,
        SHIP_OPEN,
        HAS_RETURN_ROUND,
        /**NEW_ROUND:对策需要这类物流,且当前轮已办完或已作废*/
        ROUND_IDLE,
        /**VOID_ROUND:当前轮还在,返厂到已发走后不能作废*/
        ROUND_VOIDABLE;

        /**
         * @return 不满足时的提示语,满足时返回 null
         */
        String violation(ServiceAction action, ServiceOrder order, LogisticsKind kind) {
            return switch (this) {
                case NONE -> null;
                case NOTHING_OPEN -> openLogistics(action, order);
                case MEASURE_CHOSEN_AND_NOTHING_OPEN ->
                        order.getMeasureId() == null ? "请先选择处理对策" : openLogistics(action, order);
                case SHIP_OPEN -> order.isShipOpen() ? null : "当前没有待寄出的寄件";
                case HAS_RETURN_ROUND -> order.getReturnNode() != null ? null : "当前没有返厂轮次";
                case ROUND_IDLE -> idle(order, kind);
                case ROUND_VOIDABLE -> voidable(order, kind);
            };
        }

        private static String openLogistics(ServiceAction action, ServiceOrder order) {
            if (order.isShipOpen()) {
                return "请先办完或作废当前这一轮寄件，才能" + action.label;
            }
            if (order.isReturnOpen()) {
                return "请先办完或作废当前这一轮返厂，才能" + action.label;
            }
            return null;
        }

        private static String idle(ServiceOrder order, LogisticsKind kind) {
            boolean needed = kind == LogisticsKind.SHIP ? order.isNeedShip() : order.isNeedReturn();
            if (!needed) {
                return "当前对策不需要" + kind.label;
            }
            boolean open = kind == LogisticsKind.SHIP ? order.isShipOpen() : order.isReturnOpen();
            return open ? "当前这一轮" + kind.label + "还没有办完或作废" : null;
        }

        private static String voidable(ServiceOrder order, LogisticsKind kind) {
            if (kind == LogisticsKind.SHIP) {
                return order.getShipDueDate() != null ? null : "当前没有可作废的寄件轮次";
            }
            if (order.getReturnNode() == null) {
                return "当前没有可作废的返厂轮次";
            }
            return order.getReturnNode() == ServiceReturnNode.SENT ? "返厂已发走，不能作废" : null;
        }
    }

    /**
     * @param from   允许的当前状态;CREATE 为空集合
     * @param result 结果状态;null 表示状态不变
     */
    public record Rule(Set<ServiceOrderStatus> from, ActorRule actor, Precondition precondition, ServiceOrderStatus result) {
    }

    private static final Map<ServiceAction, Rule> RULES = new EnumMap<>(ServiceAction.class);

    static {
        Set<ServiceOrderStatus> processing = EnumSet.of(PROCESSING);
        Set<ServiceOrderStatus> summarizing = EnumSet.of(SUMMARIZING);
        Set<ServiceOrderStatus> open = EnumSet.of(PROCESSING, SUMMARIZING);

        rule(CREATE, EnumSet.noneOf(ServiceOrderStatus.class), ActorRule.MEMBER, Precondition.NONE, PROCESSING);
        rule(UPDATE_INFO, open, ActorRule.ASSIGNEE, Precondition.NONE, null);
        rule(ASSIGN, open, ActorRule.ASSIGNEE_OR_ADMIN, Precondition.NONE, null);
        rule(PROCESS, open, ActorRule.ASSIGNEE, Precondition.NONE, null);
        rule(CHANGE_MEASURE, processing, ActorRule.ASSIGNEE, Precondition.NOTHING_OPEN, null);
        rule(SHIP, processing, ActorRule.ASSIGNEE, Precondition.SHIP_OPEN, null);
        rule(RETURN_NODE, processing, ActorRule.ASSIGNEE, Precondition.HAS_RETURN_ROUND, null);
        rule(NEW_ROUND, processing, ActorRule.ASSIGNEE, Precondition.ROUND_IDLE, null);
        rule(VOID_ROUND, processing, ActorRule.ASSIGNEE, Precondition.ROUND_VOIDABLE, null);
        rule(FINISH, processing, ActorRule.ASSIGNEE, Precondition.MEASURE_CHOSEN_AND_NOTHING_OPEN, SUMMARIZING);
        rule(REOPEN, summarizing, ActorRule.ASSIGNEE, Precondition.NONE, PROCESSING);
        rule(SUMMARY, summarizing, ActorRule.ASSIGNEE, Precondition.NONE, null);
        rule(CLOSE, summarizing, ActorRule.ASSIGNEE, Precondition.NONE, CLOSED);
        rule(CORRECT, EnumSet.of(CLOSED), ActorRule.ASSIGNEE_OR_ADMIN, Precondition.NONE, null);
        rule(VOID_ORDER, EnumSet.of(PROCESSING, SUMMARIZING, CLOSED), ActorRule.ADMIN, Precondition.NOTHING_OPEN, VOIDED);
        rule(LINK_DOC, open, ActorRule.ASSIGNEE_OR_ADMIN, Precondition.NONE, null);
        // 作废前要先撤销关联,已关闭的工单也要能撤
        rule(UNLINK_DOC, EnumSet.of(PROCESSING, SUMMARIZING, CLOSED), ActorRule.ASSIGNEE_OR_ADMIN_UNTIL_CLOSED,
                Precondition.NONE, null);
    }

    private ServiceOrderStateMachine() {
    }

    private static void rule(ServiceAction action, Set<ServiceOrderStatus> from, ActorRule actor,
                             Precondition precondition, ServiceOrderStatus result) {
        RULES.put(action, new Rule(from, actor, precondition, result));
    }

    public static Rule ruleOf(ServiceAction action) {
        return RULES.get(action);
    }

    /**
     * 状态和操作人是否允许,不看物流条件。用于页面按钮开关
     */
    public static boolean permits(ServiceAction action, ServiceOrder order, ServiceActor actor) {
        Rule rule = RULES.get(action);
        return rule.from().contains(order.getStatus()) && rule.actor().permits(actor, order);
    }

    /**
     * 校验动作能否执行
     *
     * @param order 当前工单;CREATE 传 null
     * @param kind  只有 NEW_ROUND、VOID_ROUND 需要
     * @return 执行后的状态
     */
    public static ServiceOrderStatus check(ServiceAction action, ServiceOrder order, ServiceActor actor, LogisticsKind kind) {
        Rule rule = RULES.get(action);
        if (rule.from().isEmpty()) {
            if (order != null) {
                throw new ServiceDomainException("工单已存在，不能再次创建");
            }
            return rule.result();
        }
        if (order == null) {
            throw ServiceDomainException.orderNotFound();
        }
        if (!rule.from().contains(order.getStatus())) {
            throw new ServiceDomainException("工单当前是「" + order.getStatus().label + "」，不能" + action.label);
        }
        if (!rule.actor().permits(actor, order)) {
            throw new ServiceDomainException("只有" + rule.actor().label + "可以" + action.label);
        }
        String violation = rule.precondition().violation(action, order, kind);
        if (violation != null) {
            throw new ServiceDomainException(violation);
        }
        return rule.result() == null ? order.getStatus() : rule.result();
    }
}
