package com.lans.scm.servicedesk;

import com.lans.scm.bean.OrderItemSaleOut;
import com.lans.scm.bean.ServiceOrder;
import com.lans.scm.bean.ServiceRecord;
import com.lans.scm.servicedesk.dto.MonthlyReport;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.lans.scm.servicedesk.ServiceReturnNode.RECEIVED;
import static com.lans.scm.servicedesk.ServiceReturnNode.REPAIRED;
import static org.junit.jupiter.api.Assertions.*;

class ServiceDeskReportTest {
    private static final YearMonth JAN = YearMonth.of(2027, 1);
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 2, 1, 8, 0);

    private long nextRecordId = 1;

    private static ServiceOrder order(long id, ServiceOrderStatus status) {
        ServiceOrder order = new ServiceOrder();
        order.setId(id);
        order.setStatus(status);
        order.setCustomerName("客户" + id);
        return order;
    }

    private ServiceRecord record(ServiceAction action, long orderId, int round, ServiceReturnNode node,
                                 String occurTime) {
        ServiceRecord record = new ServiceRecord();
        record.setId(nextRecordId++);
        record.setAction(action);
        record.setOrderId(orderId);
        record.setRound(round);
        record.setNode(node);
        record.setOccurTime(LocalDateTime.parse(occurTime));
        return record;
    }

    private ServiceRecord node(long orderId, int round, ServiceReturnNode node, String occurTime) {
        return record(ServiceAction.RETURN_NODE, orderId, round, node, occurTime);
    }

    private static OrderItemSaleOut item(String price, String outCount, String returned) {
        OrderItemSaleOut item = new OrderItemSaleOut();
        item.setPrice(new BigDecimal(price));
        item.setInvOutCount(new BigDecimal(outCount));
        item.setReturnCount(returned == null ? null : new BigDecimal(returned));
        return item;
    }

    private static MonthlyReport calculate(YearMonth month, List<ServiceOrder> monthOrders,
                                           Map<Long, List<OrderItemSaleOut>> items,
                                           List<ServiceRecord> records, ServiceOrder... repairOrders) {
        return ServiceMonthlyReportCalculator.calculate(month, NOW, monthOrders, items, records,
                List.of(repairOrders).stream().collect(Collectors.toMap(ServiceOrder::getId, Function.identity())));
    }

    @Test
    void crossMonthRepairCountsInTheMonthItWasRepaired() {
        ServiceOrder order = order(1, ServiceOrderStatus.PROCESSING);
        order.setAssigneeName("陈芳");
        List<ServiceRecord> records = List.of(
                node(1, 1, RECEIVED, "2026-12-28T10:00"),
                node(1, 1, REPAIRED, "2027-01-03T16:00"));
        MonthlyReport january = calculate(JAN, List.of(), Map.of(), records, order);
        assertEquals(1, january.getRepairRoundCount());
        assertEquals(new BigDecimal("150.0"), january.getAvgRepairHours());
        assertEquals("FW00000001", january.getRepairDetails().get(0).orderCode());
        assertEquals("陈芳", january.getRepairDetails().get(0).assigneeName());
        assertEquals(List.of(1L), january.getDrillOrderIds().get("repairTime"));
        assertEquals(0, january.getTotalCount(), "总起数按创建月份,和维修时间分开算");

        MonthlyReport december = calculate(YearMonth.of(2026, 12), List.of(), Map.of(), records, order);
        assertEquals(0, december.getRepairRoundCount());
        assertNull(december.getAvgRepairHours());
    }

    @Test
    void reLoggedRepairedMovesTheRoundToTheNewMonth() {
        ServiceOrder order = order(1, ServiceOrderStatus.PROCESSING);
        List<ServiceRecord> records = List.of(
                node(1, 1, RECEIVED, "2027-01-02T09:00"),
                node(1, 1, REPAIRED, "2027-01-20T09:00"),
                node(1, 1, RECEIVED, "2027-01-03T09:00"),
                node(1, 1, REPAIRED, "2027-02-01T07:00"));
        assertEquals(0, calculate(JAN, List.of(), Map.of(), records, order).getRepairRoundCount(),
                "最后一次修好时间在二月,一月不能再算旧记录");
        MonthlyReport february = calculate(YearMonth.of(2027, 2), List.of(), Map.of(), records, order);
        assertEquals(1, february.getRepairRoundCount());
        assertEquals(LocalDateTime.parse("2027-01-03T09:00"), february.getRepairDetails().get(0).receivedTime());
    }

    @Test
    void voidedRoundsAreExcludedAndOtherRoundsStillCount() {
        ServiceOrder order = order(1, ServiceOrderStatus.PROCESSING);
        List<ServiceRecord> records = List.of(
                node(1, 1, RECEIVED, "2027-01-01T09:00"),
                node(1, 1, REPAIRED, "2027-01-02T09:00"),
                record(ServiceAction.VOID_ROUND, 1, 1, REPAIRED, "2027-01-03T09:00"),
                node(1, 2, RECEIVED, "2027-01-04T09:00"),
                node(1, 2, REPAIRED, "2027-01-04T21:00"));
        MonthlyReport report = calculate(JAN, List.of(), Map.of(), records, order);
        assertEquals(1, report.getRepairRoundCount());
        assertEquals(2, report.getRepairDetails().get(0).round());
        assertEquals(new BigDecimal("12.0"), report.getAvgRepairHours());
    }

    @Test
    void voidedOrdersDoNotCountAtAll() {
        ServiceOrder kept = order(1, ServiceOrderStatus.CLOSED);
        ServiceOrder voided = order(2, ServiceOrderStatus.VOIDED);
        voided.setStatQuality(true);
        List<ServiceRecord> records = List.of(
                node(2, 1, RECEIVED, "2027-01-01T09:00"),
                node(2, 1, REPAIRED, "2027-01-02T09:00"));
        MonthlyReport report = calculate(JAN, List.of(kept, voided), Map.of(), records, voided);
        assertEquals(1, report.getTotalCount());
        assertEquals(0, report.getUnclosedCount());
        assertEquals(0, report.getQualityCount());
        assertEquals(0, report.getRepairRoundCount());
        assertEquals(List.of(1L), report.getDrillOrderIds().get("total"));
    }

    @Test
    void onlyPaidNetQuantityCountsAsSoldParts() {
        List<ServiceOrder> orders = List.of(order(1, ServiceOrderStatus.CLOSED), order(2, ServiceOrderStatus.CLOSED),
                order(3, ServiceOrderStatus.PROCESSING), order(4, ServiceOrderStatus.SUMMARIZING));
        Map<Long, List<OrderItemSaleOut>> items = Map.of(
                1L, List.of(item("85.00", "2", "0"), item("40.00", "1", null), item("0", "5", "0")),
                2L, List.of(item("0.00", "2", "0")),
                3L, List.of(item("85.00", "2", "2"), item("10", "1", "3")));
        MonthlyReport report = calculate(JAN, orders, items, List.of());
        assertEquals(1, report.getPartsOrderCount());
        assertEquals(new BigDecimal("3"), report.getPartsQty());
        assertEquals(new BigDecimal("25.0"), report.getPartsOrderPct());
        assertEquals(List.of(1L), report.getDrillOrderIds().get("parts"));
    }

    @Test
    void percentagesUseMonthlyTotalAndMayOverlap() {
        ServiceOrder first = order(1, ServiceOrderStatus.CLOSED);
        first.setStatQuality(true);
        first.setStatRepair(true);
        ServiceOrder second = order(2, ServiceOrderStatus.PROCESSING);
        second.setStatQuality(true);
        second.setStatTraining(true);
        ServiceOrder third = order(3, ServiceOrderStatus.SUMMARIZING);
        third.setStatCalibration(true);
        MonthlyReport report = calculate(JAN, List.of(first, second, third), Map.of(), List.of());
        assertEquals(3, report.getTotalCount());
        assertEquals(2, report.getUnclosedCount());
        assertEquals(2, report.getQualityCount());
        assertEquals(new BigDecimal("66.7"), report.getQualityPct());
        assertEquals(new BigDecimal("33.3"), report.getTrainingPct());
        assertEquals(new BigDecimal("33.3"), report.getCalibrationPct());
        assertEquals(new BigDecimal("33.3"), report.getRepairPct());
        assertEquals(List.of(1L, 2L), report.getDrillOrderIds().get("quality"));
        assertEquals(new BigDecimal("0.0"), calculate(JAN, List.of(), Map.of(), List.of()).getQualityPct());
    }
}
