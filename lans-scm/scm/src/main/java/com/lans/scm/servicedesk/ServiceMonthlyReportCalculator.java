package com.lans.scm.servicedesk;

import com.lans.scm.bean.OrderItemSaleOut;
import com.lans.scm.bean.ServiceOrder;
import com.lans.scm.bean.ServiceRecord;
import com.lans.scm.servicedesk.dto.MonthlyReport;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.function.Predicate;

/**
 * 月度统计口径,见实施方案第 4 节
 */
public final class ServiceMonthlyReportCalculator {
    private ServiceMonthlyReportCalculator() {
    }

    private record RoundKey(long orderId, int round) {
    }

    /**
     * @param monthOrders     当月创建的工单
     * @param outItemsByOrder 当月工单未撤销的出库单明细
     * @param returnRecords   返厂记录:RETURN_NODE(签收、修好)和返厂的 VOID_ROUND
     * @param repairOrders    returnRecords 涉及的工单
     */
    public static MonthlyReport calculate(YearMonth month, LocalDateTime now,
                                          List<ServiceOrder> monthOrders,
                                          Map<Long, List<OrderItemSaleOut>> outItemsByOrder,
                                          List<ServiceRecord> returnRecords,
                                          Map<Long, ServiceOrder> repairOrders) {
        // 已作废的工单整张不算:起数、各项占比、配件和维修时间
        monthOrders = monthOrders.stream().filter(o -> o.getStatus() != ServiceOrderStatus.VOIDED).toList();
        MonthlyReport report = new MonthlyReport();
        report.setMonth(month.toString());
        report.setStatTime(now);
        Map<String, List<Long>> drill = new LinkedHashMap<>();
        report.setDrillOrderIds(drill);

        int total = monthOrders.size();
        report.setTotalCount(total);
        drill.put("total", ids(monthOrders, o -> true));
        drill.put("unclosed", ids(monthOrders, o -> o.getStatus() != ServiceOrderStatus.CLOSED));
        drill.put("quality", ids(monthOrders, ServiceOrder::isStatQuality));
        drill.put("training", ids(monthOrders, ServiceOrder::isStatTraining));
        drill.put("calibration", ids(monthOrders, ServiceOrder::isStatCalibration));
        drill.put("repair", ids(monthOrders, ServiceOrder::isStatRepair));

        BigDecimal partsQty = BigDecimal.ZERO;
        List<Long> partsOrders = new ArrayList<>();
        for (ServiceOrder order : monthOrders) {
            BigDecimal qty = ServicePaidParts.paidQty(outItemsByOrder.getOrDefault(order.getId(), List.of()));
            if (qty.signum() > 0) {
                partsOrders.add(order.getId());
                partsQty = partsQty.add(qty);
            }
        }
        drill.put("parts", partsOrders);

        report.setUnclosedCount(drill.get("unclosed").size());
        report.setQualityCount(drill.get("quality").size());
        report.setQualityPct(percent(report.getQualityCount(), total));
        report.setTrainingCount(drill.get("training").size());
        report.setTrainingPct(percent(report.getTrainingCount(), total));
        report.setCalibrationCount(drill.get("calibration").size());
        report.setCalibrationPct(percent(report.getCalibrationCount(), total));
        report.setRepairCount(drill.get("repair").size());
        report.setRepairPct(percent(report.getRepairCount(), total));
        report.setPartsOrderCount(partsOrders.size());
        report.setPartsOrderPct(percent(partsOrders.size(), total));
        report.setPartsQty(partsQty.stripTrailingZeros().scale() < 0 ? partsQty.setScale(0) : partsQty.stripTrailingZeros());

        addRepairRounds(report, month, returnRecords, repairOrders);
        return report;
    }

    /**
     * 先取每轮签收和修好各自的最后一条记录,再按修好时间归月。顺序反了,更正过日期的返修会算错月份
     */
    private static void addRepairRounds(MonthlyReport report, YearMonth month,
                                        List<ServiceRecord> records, Map<Long, ServiceOrder> orders) {
        Set<RoundKey> voided = new HashSet<>();
        Map<RoundKey, ServiceRecord> received = new HashMap<>();
        Map<RoundKey, ServiceRecord> repaired = new HashMap<>();
        records.stream().sorted(Comparator.comparing(ServiceRecord::getId)).forEach(r -> {
            if (r.getNode() == null || r.getRound() == null) {
                return;
            }
            RoundKey key = new RoundKey(r.getOrderId(), r.getRound());
            if (r.getAction() == ServiceAction.VOID_ROUND) {
                voided.add(key);
            } else if (r.getAction() == ServiceAction.RETURN_NODE && r.getNode() == ServiceReturnNode.RECEIVED) {
                received.put(key, r);
            } else if (r.getAction() == ServiceAction.RETURN_NODE && r.getNode() == ServiceReturnNode.REPAIRED) {
                repaired.put(key, r);
            }
        });

        List<MonthlyReport.RepairDetail> details = new ArrayList<>();
        long totalMinutes = 0;
        for (Map.Entry<RoundKey, ServiceRecord> entry : repaired.entrySet()) {
            RoundKey key = entry.getKey();
            ServiceRecord start = received.get(key);
            LocalDateTime end = entry.getValue().getOccurTime();
            ServiceOrder order = orders.get(key.orderId());
            if (voided.contains(key) || start == null || order == null
                    || order.getStatus() == ServiceOrderStatus.VOIDED || !YearMonth.from(end).equals(month)) {
                continue;
            }
            long minutes = Duration.between(start.getOccurTime(), end).toMinutes();
            totalMinutes += minutes;
            details.add(new MonthlyReport.RepairDetail(order.getId(), order.getCode(), order.getCustomerName(),
                    order.getSerialCode(), order.getGoodsName(), order.getAssigneeName(), key.round(),
                    start.getOccurTime(), end, hours(minutes, 1)));
        }
        details.sort(Comparator.comparing(MonthlyReport.RepairDetail::orderId)
                .thenComparing(MonthlyReport.RepairDetail::round));
        report.setRepairDetails(details);
        report.setRepairRoundCount(details.size());
        report.setAvgRepairHours(details.isEmpty() ? null : hours(totalMinutes, details.size()));
        report.getDrillOrderIds().put("repairTime",
                details.stream().map(MonthlyReport.RepairDetail::orderId).distinct().toList());
    }

    private static BigDecimal hours(long minutes, int rounds) {
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60L * rounds), 1, RoundingMode.HALF_UP);
    }

    private static BigDecimal percent(int count, int total) {
        if (total == 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return BigDecimal.valueOf(count * 100L).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP);
    }

    private static List<Long> ids(List<ServiceOrder> orders, Predicate<ServiceOrder> filter) {
        return orders.stream().filter(filter).map(ServiceOrder::getId).toList();
    }
}
