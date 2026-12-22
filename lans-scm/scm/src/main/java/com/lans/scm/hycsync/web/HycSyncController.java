package com.lans.scm.hycsync.web;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.common.RoleTags;
import com.lans.scm.hycsync.entity.HycFieldMapping;
import com.lans.scm.hycsync.entity.HycSyncLog;
import com.lans.scm.hycsync.exception.HycAccessDeniedException;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.model.HycSyncScope;
import com.lans.scm.hycsync.service.HycConfigService;
import com.lans.scm.hycsync.service.HycOutboundVerificationService;
import com.lans.scm.hycsync.service.HycReconcileService;
import com.lans.scm.hycsync.service.HycSyncAuditService;
import com.lans.scm.hycsync.service.HycSyncOrchestrator;
import com.lans.scm.hycsync.web.HycWebDto.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/hyc")
public class HycSyncController {
    private final HycConfigService configService;
    private final HycSyncOrchestrator orchestrator;
    private final HycSyncAuditService auditService;
    private final HycReconcileService reconcileService;
    private final HycOutboundVerificationService verificationService;

    public HycSyncController(
            HycConfigService configService,
            HycSyncOrchestrator orchestrator,
            HycSyncAuditService auditService,
            HycReconcileService reconcileService,
            HycOutboundVerificationService verificationService
    ) {
        this.configService = configService;
        this.orchestrator = orchestrator;
        this.auditService = auditService;
        this.reconcileService = reconcileService;
        this.verificationService = verificationService;
    }

    @GetMapping("/config/get")
    public Result getConfig() {
        int enterpriseId = requireAdminEnterpriseId();
        return Result.success(configService.getConfigView(enterpriseId));
    }

    @PostMapping("/config/save")
    public Result saveConfig(@RequestBody HycConfigSaveRequest request) {
        int enterpriseId = requireAdminEnterpriseId();
        return Result.success(configService.saveConfig(enterpriseId, request));
    }

    @PostMapping("/config/test")
    public Result testConnection(@RequestBody(required = false) HycConfigTestRequest request) {
        int enterpriseId = requireAdminEnterpriseId();
        return Result.success(configService.testConnection(enterpriseId, request));
    }

    /** Authorization panel: ticket freshness, token validity, readiness and last sanitized error. */
    @GetMapping("/auth/status")
    public Result authStatus() {
        int enterpriseId = requireAdminEnterpriseId();
        return Result.success(configService.authStatus(enterpriseId));
    }

    /** Asks Chanjet to push a fresh appTicket to the configured message address right away. */
    @PostMapping("/config/resend-ticket")
    public Result resendTicket() {
        int enterpriseId = requireAdminEnterpriseId();
        return Result.success(configService.resendTicket(enterpriseId));
    }

    @GetMapping("/mapping/list")
    public Result listMappings(@RequestParam(required = false) String mappingType) {
        int enterpriseId = requireAdminEnterpriseId();
        List<HycFieldMapping> list = configService.listMappings(enterpriseId, mappingType);
        return Result.success(list);
    }

    @PostMapping("/mapping/save")
    public Result saveMapping(@RequestBody HycMappingSaveRequest request) {
        int enterpriseId = requireAdminEnterpriseId();
        HycFieldMapping saved = configService.saveMapping(enterpriseId, request);
        return Result.success(saved);
    }

    @PostMapping("/mapping/delete")
    public Result deleteMapping(@RequestBody HycMappingDeleteRequest request) {
        int enterpriseId = requireAdminEnterpriseId();
        if (request == null || request.id() == null) {
            throw new HycBoundaryException("INVALID_MAPPING", "Mapping id is required");
        }
        return Result.success(configService.deleteMapping(enterpriseId, request.id()));
    }

    @PostMapping("/sync/trigger")
    public Result triggerSync(@RequestBody HycSyncTriggerRequest request) {
        int enterpriseId = requireAdminEnterpriseId();
        if (request == null) {
            throw new HycBoundaryException("INVALID_SYNC_SCOPE", "Trigger payload must not be null");
        }
        HycSyncScope scope = HycSyncScope.parse(request.scope());
        boolean fullSync = Boolean.TRUE.equals(request.fullSync());
        Map<String, Object> summary = orchestrator.trigger(enterpriseId, scope, fullSync);
        return Result.success(summary);
    }

    @PostMapping("/sync/retry")
    public Result retrySync(@RequestBody HycSyncRetryRequest request) {
        int enterpriseId = requireAdminEnterpriseId();
        if (request == null) {
            throw new HycBoundaryException("INVALID_RETRY", "Retry payload must not be null");
        }
        Map<String, Object> result = orchestrator.retry(
                enterpriseId, request.logId(), request.bizType(), request.externalKey()
        );
        return Result.success(result);
    }

    /**
     * Compensation check for VERIFY_REQUIRED write-backs: queries Chanjet by voucher code and,
     * with an explicit action, records the confirmed outcome. Never re-sends the bill.
     */
    @PostMapping("/outbound/verify")
    public Result verifyOutbound(@RequestBody HycOutboundVerifyRequest request) {
        int enterpriseId = requireAdminEnterpriseId();
        String operator = LansTools.getUser() == null ? "system" : LansTools.getUser().getNickname();
        return Result.success(verificationService.verify(enterpriseId, operator, request));
    }

    @GetMapping("/log/list")
    public Result listLogs(
            @RequestParam(defaultValue = "1") long currentPage,
            @RequestParam(defaultValue = "20") long pageSize,
            @RequestParam(required = false) String syncType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String bizKey
    ) {
        int enterpriseId = requireAdminEnterpriseId();
        Page<HycSyncLog> page = auditService.queryLogs(enterpriseId, currentPage, pageSize, syncType, status, bizKey);
        return Result.success(page);
    }

    @GetMapping("/reconcile")
    public Result reconcile() {
        int enterpriseId = requireAdminEnterpriseId();
        HycReconcileReport report = reconcileService.reconcile(enterpriseId);
        return Result.success(report);
    }

    private int requireAdminEnterpriseId() {
        if (LansTools.getUser() == null
                || !(LansTools.hasRole(RoleTags.SYS) || LansTools.hasRole(RoleTags.QYGLY))) {
            throw new HycAccessDeniedException("Admin role (role_sys or role_qygly) is required for HYC sync API");
        }
        int enterpriseId = LansTools.getEnterPriseId();
        if (enterpriseId <= 0) {
            throw new HycAccessDeniedException("Valid enterpriseId is required for HYC sync API");
        }
        return enterpriseId;
    }
}
