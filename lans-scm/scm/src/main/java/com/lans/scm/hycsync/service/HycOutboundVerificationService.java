package com.lans.scm.hycsync.service;

import com.lans.scm.hycsync.adapter.HycClientRouter;
import com.lans.scm.hycsync.entity.HycSyncIdempotency;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.model.*;
import com.lans.scm.hycsync.port.HycClient;
import com.lans.scm.hycsync.web.HycWebDto.HycOutboundVerifyRequest;
import com.lans.scm.hycsync.web.HycWebDto.HycOutboundVerifyResult;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Compensation verification for VERIFY_REQUIRED write-backs: queries the official
 * {@code salesstockout/list} by voucher code (then external code) and lets an administrator
 * confirm what really happened. It never re-sends anything.
 */
@Service
public class HycOutboundVerificationService {
    public static final String ACTION_CHECK = "CHECK";
    public static final String ACTION_CONFIRM_CREATED = "CONFIRM_CREATED";
    public static final String ACTION_CONFIRM_ABSENT = "CONFIRM_ABSENT";

    private final com.fasterxml.jackson.databind.ObjectMapper mapper;
    private final HycConfigService configService;
    private final HycClientRouter clientRouter;
    private final HycSyncAuditService auditService;

    public HycOutboundVerificationService(HycConfigService configService, HycClientRouter clientRouter,
                                          HycSyncAuditService auditService, com.fasterxml.jackson.databind.ObjectMapper mapper) {
        this.mapper = mapper;
        this.configService = configService;
        this.clientRouter = clientRouter;
        this.auditService = auditService;
    }

    public HycOutboundVerifyResult verify(int enterpriseId, String operator, HycOutboundVerifyRequest request) {
        if (request == null || request.externalKey() == null || request.externalKey().isBlank()) {
            throw new HycBoundaryException("INVALID_VERIFY", "externalKey (LANS outbound code) is required");
        }
        String key = request.externalKey().trim();
        String action = request.action() == null || request.action().isBlank()
                ? ACTION_CHECK : request.action().trim().toUpperCase(java.util.Locale.ROOT);
        if (!ACTION_CHECK.equals(action) && !ACTION_CONFIRM_CREATED.equals(action) && !ACTION_CONFIRM_ABSENT.equals(action)) {
            throw new HycBoundaryException("INVALID_VERIFY", "action must be CHECK, CONFIRM_CREATED or CONFIRM_ABSENT");
        }
        HycSyncIdempotency row = auditService.findIdempotency(enterpriseId, HycBizType.SALE_OUTBOUND, key)
                .orElseThrow(() -> new HycSyncException("OUTBOUND_NOT_FOUND", "No write-back record for " + key));
        String statusBefore = row.getStatus();
        if (!HycSyncStatus.VERIFY_REQUIRED.name().equals(statusBefore)) {
            return new HycOutboundVerifyResult(key, statusBefore, statusBefore, action, false, 0, List.of(),
                    "该单据当前状态为 " + statusBefore + "，无需核对；只有 VERIFY_REQUIRED 才能执行查询核对。",
                    "只有结果未知的单据需要核对。", null, row.getHycBillNo());
        }

        HycConnectionSpec spec = configService.toConnectionSpec(configService.requireConfigEntity(enterpriseId));
        if (spec.adapterMode() != HycAdapterMode.REAL || !spec.bookId().equals(row.getTargetBookId())
                || HycSyncAuditService.isSimulatedKey(key)) {
            throw new HycSyncException("VERIFY_TARGET_MISMATCH", "Restore the original REAL book before verification");
        }
        HycClient client = clientRouter.route(spec.adapterMode());
        List<HycSaleOutboundRecord> matches = new ArrayList<>(client.querySaleOutbounds(spec, key));

        String recommendation;
        String message;
        if (matches.isEmpty()) {
            recommendation = "NOT_FOUND";
            message = "畅捷通未查到该单号的出库单。若确认平台确实未生成（可稍后再次查询排除延迟），可用 CONFIRM_ABSENT 结束核对并允许重推。";
        } else if (matches.size() == 1) {
            HycSaleOutboundRecord m = matches.get(0);
            recommendation = "CONFIRM_CREATED";
            message = "查到 1 张出库单（code=" + m.code() + ", 客户=" + m.soldToCustCode() + "，明细 "
                    + m.lines().size() + " 行）。请核对客户、明细与来源订单后用 CONFIRM_CREATED 登记为已回写。";
        } else {
            recommendation = "MULTIPLE_FOUND";
            message = "查到 " + matches.size() + " 张同单号出库单，请人工在畅捷通中核实，禁止自动确认。";
        }

        String statusAfter = statusBefore;
        HycSaleOutboundRecord confirmed = null;
        if (ACTION_CONFIRM_CREATED.equals(action)) {
            if (matches.size() != 1) {
                throw new HycSyncException("VERIFY_MISMATCH",
                        "CONFIRM_CREATED requires exactly one Chanjet bill, found " + matches.size());
            }
            HycSaleOutboundRecord m = matches.get(0);
            if (m.hycBillId() == null || m.hycBillId().isBlank() || !(key.equals(m.code()) || key.equals(m.externalCode()))) {
                throw new HycSyncException("VERIFY_MISMATCH", "Missing bill id or mismatched outbound code");
            }
            if (!matchesFrozen(row, m)) {
                throw new HycSyncException("VERIFY_MISMATCH", "Check customer, date, order, quantities and amounts");
            }
            HycSyncIdempotency updated = auditService.confirmVerified(enterpriseId, key, operator, m.hycBillId(), m.code());
            statusAfter = updated.getStatus();
            confirmed = m;
            message = "已登记为 SUCCESS：hycBillId=" + m.hycBillId() + "，hycBillNo=" + m.code();
        } else if (ACTION_CONFIRM_ABSENT.equals(action)) {
            if (!matches.isEmpty() || request.note() == null || request.note().isBlank()) {
                throw new HycSyncException("VERIFY_MISMATCH",
                        "CONFIRM_ABSENT requires that Chanjet has no bill for " + key + ", found " + matches.size());
            }
            HycSyncIdempotency updated = auditService.confirmAbsent(enterpriseId, key, operator, request.note());
            statusAfter = updated.getStatus();
            message = "已确认平台未生成，状态回到 FAILED，可受控重推。";
        }
        return new HycOutboundVerifyResult(key, statusBefore, statusAfter, action, !matches.isEmpty(),
                matches.size(), matches, recommendation, message,
                confirmed == null ? null : confirmed.hycBillId(), confirmed == null ? null : confirmed.code());
    }

    private boolean matchesFrozen(HycSyncIdempotency row, HycSaleOutboundRecord bill) {
        try {
            var sent = mapper.readTree(row.getRequestPayload());
            if (!sent.path("soldToCustCode").asText().equals(bill.soldToCustCode())
                    || !sent.path("refVoucherId").asText().equals(bill.refVoucherId())
                    || !sent.path("bizDate").asText().equals(String.valueOf(bill.bizDate()))
                    || !sent.path("detailList").isArray() || bill.lines().isEmpty()) return false;
            List<HycSaleOutboundRecord.Line> remaining = new ArrayList<>(bill.lines());
            for (var line : sent.path("detailList")) {
                var match = remaining.stream().filter(remote ->
                        line.path("productCode").asText().equals(remote.productCode())
                        && line.path("warehouseCode").asText().equals(remote.warehouseCode())
                        && remote.quantity() != null && remote.amount() != null
                        && new java.math.BigDecimal(line.path("transQty").asText()).compareTo(remote.quantity()) == 0
                        && new java.math.BigDecimal(line.path("amount").asText()).compareTo(remote.amount()) == 0)
                        .findFirst();
                if (match.isEmpty()) return false;
                remaining.remove(match.get());
            }
            return remaining.isEmpty();
        } catch (java.io.IOException | IllegalArgumentException ex) {
            return false;
        }
    }
}
