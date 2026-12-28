package com.lans.scm.servicedesk;

import com.lans.scm.bean.ServiceOrder;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Set;

import static com.lans.scm.servicedesk.ServiceAction.*;
import static com.lans.scm.servicedesk.ServiceOrderStatus.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * 期望值照技术设计第 3 节的流转表手写,每一行都查全部状态和三种操作人
 */
class ServiceDeskStateMachineTest {
    private static final ServiceActor ASSIGNEE = new ServiceActor(1, "责任人", 9, false);
    private static final ServiceActor OTHER = new ServiceActor(2, "同事", 9, false);
    private static final ServiceActor ADMIN = new ServiceActor(3, "管理员", 9, true);

    private enum Who { ASSIGNEE_ONLY, ASSIGNEE_OR_ADMIN, ASSIGNEE_UNTIL_CLOSED, ADMIN_ONLY }

    private record Row(ServiceAction action, Set<ServiceOrderStatus> from, Who who, ServiceOrderStatus to) {
    }

    private static final Set<ServiceOrderStatus> P = EnumSet.of(PROCESSING);
    private static final Set<ServiceOrderStatus> S = EnumSet.of(SUMMARIZING);
    private static final Set<ServiceOrderStatus> PS = EnumSet.of(PROCESSING, SUMMARIZING);
    private static final Set<ServiceOrderStatus> C = EnumSet.of(CLOSED);

    private static final Set<ServiceOrderStatus> PSC = EnumSet.of(PROCESSING, SUMMARIZING, CLOSED);

    /**to 为 null 表示状态不变*/
    private static final Row[] ROWS = {
            new Row(UPDATE_INFO, PS, Who.ASSIGNEE_ONLY, null),
            new Row(ASSIGN, PS, Who.ASSIGNEE_OR_ADMIN, null),
            new Row(PROCESS, PS, Who.ASSIGNEE_ONLY, null),
            new Row(CHANGE_MEASURE, P, Who.ASSIGNEE_ONLY, null),
            new Row(SHIP, P, Who.ASSIGNEE_ONLY, null),
            new Row(RETURN_NODE, P, Who.ASSIGNEE_ONLY, null),
            new Row(NEW_ROUND, P, Who.ASSIGNEE_ONLY, null),
            new Row(VOID_ROUND, P, Who.ASSIGNEE_ONLY, null),
            new Row(FINISH, P, Who.ASSIGNEE_ONLY, SUMMARIZING),
            new Row(REOPEN, S, Who.ASSIGNEE_ONLY, PROCESSING),
            new Row(SUMMARY, S, Who.ASSIGNEE_ONLY, null),
            new Row(CLOSE, S, Who.ASSIGNEE_ONLY, CLOSED),
            new Row(CORRECT, C, Who.ASSIGNEE_OR_ADMIN, null),
            new Row(LINK_DOC, PS, Who.ASSIGNEE_OR_ADMIN, null),
            new Row(UNLINK_DOC, PSC, Who.ASSIGNEE_UNTIL_CLOSED, null),
            new Row(VOID_ORDER, PSC, Who.ADMIN_ONLY, VOIDED),
    };

    /**让物流条件成立的工单:寄件动作有待寄出,返厂动作有返厂轮,结束类动作没有未办完的物流*/
    private static ServiceOrder order(ServiceOrderStatus status, ServiceAction action, LogisticsKind kind) {
        ServiceOrder order = new ServiceOrder();
        order.setStatus(status);
        order.setAssigneeId(ASSIGNEE.userId());
        order.setMeasureId(5L);
        order.setNeedShip(true);
        order.setNeedReturn(true);
        if (action == SHIP || (action == VOID_ROUND && kind == LogisticsKind.SHIP)) {
            openShip(order);
        }
        if (action == RETURN_NODE || (action == VOID_ROUND && kind == LogisticsKind.RETURN)) {
            order.setReturnRound(1);
            order.setReturnNode(ServiceReturnNode.WAITING);
        }
        return order;
    }

    private static void openShip(ServiceOrder order) {
        order.setShipRound(1);
        order.setShipDueDate(LocalDate.of(2026, 12, 1));
    }

    private static LogisticsKind kindFor(ServiceAction action) {
        return action == NEW_ROUND || action == VOID_ROUND ? LogisticsKind.SHIP : null;
    }

    @Test
    void everyRowAcceptsExactlyItsStatusesAndActors() {
        for (Row row : ROWS) {
            for (ServiceOrderStatus status : ServiceOrderStatus.values()) {
                for (ServiceActor actor : new ServiceActor[]{ASSIGNEE, OTHER, ADMIN}) {
                    LogisticsKind kind = kindFor(row.action());
                    ServiceOrder order = order(status, row.action(), kind);
                    boolean allowed = row.from().contains(status) && switch (row.who()) {
                        case ASSIGNEE_ONLY -> actor == ASSIGNEE;
                        case ASSIGNEE_OR_ADMIN -> actor == ASSIGNEE || actor == ADMIN;
                        case ASSIGNEE_UNTIL_CLOSED -> actor == ADMIN || actor == ASSIGNEE && status != CLOSED;
                        case ADMIN_ONLY -> actor == ADMIN;
                    };
                    String label = row.action() + " " + status + " " + actor.name();
                    assertEquals(allowed, ServiceOrderStateMachine.permits(row.action(), order, actor), label);
                    if (allowed) {
                        assertEquals(row.to() == null ? status : row.to(),
                                ServiceOrderStateMachine.check(row.action(), order, actor, kind), label);
                    } else {
                        assertThrows(ServiceDomainException.class,
                                () -> ServiceOrderStateMachine.check(row.action(), order, actor, kind), label);
                    }
                }
            }
        }
    }

    @Test
    void everyActionHasARow() {
        for (ServiceAction action : ServiceAction.values()) {
            assertNotNull(ServiceOrderStateMachine.ruleOf(action), action.name());
        }
        assertEquals(ServiceAction.values().length, ROWS.length + 1, "除 CREATE 外每个动作都要在上面列出");
    }

    @Test
    void createNeedsNoExistingOrder() {
        assertEquals(PROCESSING, ServiceOrderStateMachine.check(CREATE, null, OTHER, null));
        ServiceOrder existing = order(PROCESSING, CREATE, null);
        assertThrows(ServiceDomainException.class,
                () -> ServiceOrderStateMachine.check(CREATE, existing, ASSIGNEE, null));
    }

    @Test
    void openLogisticsBlocksChangeMeasureAndFinish() {
        for (ServiceAction action : new ServiceAction[]{CHANGE_MEASURE, FINISH}) {
            ServiceOrder shipping = order(PROCESSING, action, null);
            openShip(shipping);
            assertRejected(action, shipping, null);

            ServiceOrder returning = order(PROCESSING, action, null);
            returning.setReturnRound(1);
            returning.setReturnNode(ServiceReturnNode.REPAIRED);
            assertRejected(action, returning, null);

            // 寄出和发走之后不再阻塞
            returning.setReturnNode(ServiceReturnNode.SENT);
            openShip(returning);
            returning.setShippedTime(LocalDateTime.of(2026, 12, 2, 9, 0));
            ServiceOrderStateMachine.check(action, returning, ASSIGNEE, null);
        }
    }

    @Test
    void openLogisticsBlocksVoidingTheOrder() {
        ServiceOrder shipping = order(PROCESSING, VOID_ORDER, null);
        openShip(shipping);
        assertThrows(ServiceDomainException.class,
                () -> ServiceOrderStateMachine.check(VOID_ORDER, shipping, ADMIN, null));

        ServiceOrder returning = order(PROCESSING, VOID_ORDER, null);
        returning.setReturnRound(1);
        returning.setReturnNode(ServiceReturnNode.RECEIVED);
        assertThrows(ServiceDomainException.class,
                () -> ServiceOrderStateMachine.check(VOID_ORDER, returning, ADMIN, null));
        returning.setReturnNode(ServiceReturnNode.SENT);
        assertEquals(VOIDED, ServiceOrderStateMachine.check(VOID_ORDER, returning, ADMIN, null));
    }

    @Test
    void finishRequiresAMeasure() {
        ServiceOrder order = order(PROCESSING, FINISH, null);
        order.setMeasureId(null);
        assertRejected(FINISH, order, null);
    }

    @Test
    void shipAndReturnNodeNeedTheirRound() {
        ServiceOrder idle = order(PROCESSING, PROCESS, null);
        assertRejected(SHIP, idle, null);
        assertRejected(RETURN_NODE, idle, null);

        // 发走后仍可重登节点(更正),但寄出过的寄件不能再登记寄出
        ServiceOrder sent = order(PROCESSING, RETURN_NODE, null);
        sent.setReturnNode(ServiceReturnNode.SENT);
        ServiceOrderStateMachine.check(RETURN_NODE, sent, ASSIGNEE, null);
    }

    @Test
    void newRoundNeedsTheMeasureFlagAndAFinishedOrVoidedRound() {
        for (LogisticsKind kind : LogisticsKind.values()) {
            ServiceOrder idle = order(PROCESSING, NEW_ROUND, kind);
            ServiceOrderStateMachine.check(NEW_ROUND, idle, ASSIGNEE, kind);

            idle.setNeedShip(false);
            idle.setNeedReturn(false);
            assertRejected(NEW_ROUND, idle, kind);
        }
        ServiceOrder open = order(PROCESSING, NEW_ROUND, null);
        openShip(open);
        assertRejected(NEW_ROUND, open, LogisticsKind.SHIP);
        open.setReturnNode(ServiceReturnNode.TRANSIT);
        assertRejected(NEW_ROUND, open, LogisticsKind.RETURN);
    }

    @Test
    void voidRoundNeedsARoundAndStopsOnceReturnIsSent() {
        ServiceOrder idle = order(PROCESSING, PROCESS, null);
        assertRejected(VOID_ROUND, idle, LogisticsKind.SHIP);
        assertRejected(VOID_ROUND, idle, LogisticsKind.RETURN);

        ServiceOrder received = order(PROCESSING, VOID_ROUND, LogisticsKind.RETURN);
        received.setReturnNode(ServiceReturnNode.RECEIVED);
        ServiceOrderStateMachine.check(VOID_ROUND, received, ASSIGNEE, LogisticsKind.RETURN);
        received.setReturnNode(ServiceReturnNode.SENT);
        assertRejected(VOID_ROUND, received, LogisticsKind.RETURN);
    }

    private static void assertRejected(ServiceAction action, ServiceOrder order, LogisticsKind kind) {
        assertThrows(ServiceDomainException.class,
                () -> ServiceOrderStateMachine.check(action, order, ASSIGNEE, kind), action.name());
    }
}
