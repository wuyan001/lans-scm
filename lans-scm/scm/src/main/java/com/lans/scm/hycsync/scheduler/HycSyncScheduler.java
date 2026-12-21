package com.lans.scm.hycsync.scheduler;

import com.lans.scm.hycsync.entity.HycSyncConfig;
import com.lans.scm.hycsync.model.HycSyncScope;
import com.lans.scm.hycsync.service.HycConfigService;
import com.lans.scm.hycsync.service.HycSyncOrchestrator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class HycSyncScheduler {
    private static final ZoneId ZONE_CN = ZoneId.of("Asia/Shanghai");

    private final HycConfigService configService;
    private final HycSyncOrchestrator orchestrator;
    private final ConcurrentHashMap<String, LocalDateTime> lastExecuted = new ConcurrentHashMap<>();

    public HycSyncScheduler(HycConfigService configService, HycSyncOrchestrator orchestrator) {
        this.configService = configService;
        this.orchestrator = orchestrator;
    }

    @Scheduled(
            initialDelayString = "${hyc.sync.scheduler.initial-delay-ms:15000}",
            fixedDelayString = "${hyc.sync.scheduler.poll-ms:60000}"
    )
    public void pollTenants() {
        List<HycSyncConfig> enabledConfigs;
        try {
            enabledConfigs = configService.listEnabledConfigs();
        } catch (RuntimeException ex) {
            log.debug("Skipping HYC scheduler tick (config table unavailable or query failed): {}", ex.getMessage());
            return;
        }
        LocalDateTime now = LocalDateTime.now(ZONE_CN);
        for (HycSyncConfig config : enabledConfigs) {
            int enterpriseId = config.getEnterpriseId();
            evaluateAndRun(enterpriseId, HycSyncScope.MASTER, config.getMasterCron(),
                    earliestMasterSyncAt(config), now);
            if (Boolean.TRUE.equals(config.getSyncSaleOrder())) {
                evaluateAndRun(enterpriseId, HycSyncScope.SALE_ORDER, config.getOrderCron(),
                        config.getLastOrderSyncAt(), now);
            }
            if (Boolean.TRUE.equals(config.getSyncSaleOutbound()) && outboundGateReady(config)) {
                evaluateAndRun(enterpriseId, HycSyncScope.SALE_OUTBOUND, config.getOutboundCron(),
                        config.getLastOutboundSyncAt(), now);
            }
        }
    }

    /** Real write-backs stay off until the start instant is configured; FAKE drills may run. */
    private boolean outboundGateReady(HycSyncConfig config) {
        return "FAKE".equalsIgnoreCase(config.getAdapterMode()) || config.getOutboundEnabledFrom() != null;
    }

    private void evaluateAndRun(
            int enterpriseId,
            HycSyncScope scope,
            String cronExpr,
            Date persistedLastRun,
            LocalDateTime now
    ) {
        if (cronExpr == null || !CronExpression.isValidExpression(cronExpr)) {
            return;
        }
        String key = enterpriseId + ":" + scope.name();
        LocalDateTime baseline = lastExecuted.get(key);
        if (baseline == null && persistedLastRun != null) {
            baseline = persistedLastRun.toInstant().atZone(ZONE_CN).toLocalDateTime();
        }
        if (baseline == null) {
            baseline = now.minusMinutes(1);
        }
        CronExpression cron = CronExpression.parse(cronExpr);
        LocalDateTime nextDue = cron.next(baseline);
        if (nextDue != null && !nextDue.isAfter(now)) {
            lastExecuted.put(key, now);
            try {
                orchestrator.trigger(enterpriseId, scope, false);
            } catch (RuntimeException ex) {
                log.error("Scheduled HYC sync failed for enterpriseId={}, scope={}: {}",
                        enterpriseId, scope, ex.getClass().getSimpleName());
            }
        }
    }

    private Date earliestMasterSyncAt(HycSyncConfig config) {
        Date earliest = null;
        for (Date d : new Date[]{
                config.getLastGoodsSyncAt(),
                config.getLastSupplierSyncAt(),
                config.getLastWarehouseSyncAt(),
                config.getLastCustomerSyncAt()
        }) {
            if (d != null && (earliest == null || d.before(earliest))) {
                earliest = d;
            }
        }
        return earliest;
    }
}
