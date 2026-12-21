package com.lans.scm.hycsync.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lans.scm.hycsync.adapter.HycClientRouter;
import com.lans.scm.hycsync.adapter.HycHttp;
import com.lans.scm.hycsync.auth.ChanjetAuthProtocol;
import com.lans.scm.hycsync.auth.ChanjetTokenProvider;
import com.lans.scm.hycsync.auth.HycAuthStateService;
import com.lans.scm.hycsync.boundary.HycConfigValidator;
import com.lans.scm.hycsync.crypto.HycSecretCipher;
import com.lans.scm.hycsync.entity.HycAuthState;
import com.lans.scm.hycsync.entity.HycFieldMapping;
import com.lans.scm.hycsync.entity.HycSyncConfig;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.mapping.HycMappingTable;
import com.lans.scm.hycsync.mapper.HycFieldMappingMapper;
import com.lans.scm.hycsync.mapper.HycSyncConfigMapper;
import com.lans.scm.hycsync.model.*;
import com.lans.scm.hycsync.web.HycWebDto.HycAuthStatusView;
import com.lans.scm.hycsync.web.HycWebDto.HycConfigSaveRequest;
import com.lans.scm.hycsync.web.HycWebDto.HycConfigTestRequest;
import com.lans.scm.hycsync.web.HycWebDto.HycConfigView;
import com.lans.scm.hycsync.web.HycWebDto.HycMappingSaveRequest;
import com.lans.scm.hycsync.web.HycWebDto.HycResendTicketResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class HycConfigService {
    public static final String TICKET_CALLBACK_PATH = "/integration/chanjet/ticket";
    private static final String DATE_TIME_FORMAT = "yyyy-MM-dd HH:mm:ss";

    private final HycSyncConfigMapper configMapper;
    private final HycFieldMappingMapper mappingMapper;
    private final HycConfigValidator validator;
    private final HycSecretCipher cipher;
    private final HycClientRouter clientRouter;
    private final HycAuthStateService authStateService;
    private final ChanjetTokenProvider tokenProvider;
    private final ChanjetAuthProtocol authProtocol;

    public HycConfigService(
            HycSyncConfigMapper configMapper,
            HycFieldMappingMapper mappingMapper,
            HycConfigValidator validator,
            HycSecretCipher cipher,
            HycClientRouter clientRouter,
            HycAuthStateService authStateService,
            ChanjetTokenProvider tokenProvider,
            ChanjetAuthProtocol authProtocol
    ) {
        this.configMapper = configMapper;
        this.mappingMapper = mappingMapper;
        this.validator = validator;
        this.cipher = cipher;
        this.clientRouter = clientRouter;
        this.authStateService = authStateService;
        this.tokenProvider = tokenProvider;
        this.authProtocol = authProtocol;
    }

    public Optional<HycSyncConfig> findConfigEntity(int enterpriseId) {
        HycSyncConfig config = configMapper.selectOne(new LambdaQueryWrapper<HycSyncConfig>()
                .eq(HycSyncConfig::getEnterpriseId, enterpriseId)
                .last("LIMIT 1"));
        return Optional.ofNullable(config);
    }

    public HycSyncConfig requireConfigEntity(int enterpriseId) {
        return findConfigEntity(enterpriseId)
                .orElseThrow(() -> new HycSyncException(
                        "CONFIG_NOT_FOUND",
                        "HYC sync configuration not found for enterpriseId=" + enterpriseId
                ));
    }

    public List<HycSyncConfig> listEnabledConfigs() {
        return configMapper.selectList(new LambdaQueryWrapper<HycSyncConfig>()
                .eq(HycSyncConfig::getEnabled, Boolean.TRUE));
    }

    /** Configs carrying a message key: the ticket callback finds the decrypting tenant among them. */
    public List<HycSyncConfig> listConfigsWithMessageKey() {
        return configMapper.selectList(new LambdaQueryWrapper<HycSyncConfig>()
                .isNotNull(HycSyncConfig::getEncryptKeyEncrypted)
                .ne(HycSyncConfig::getEncryptKeyEncrypted, ""));
    }

    public HycConfigView getConfigView(int enterpriseId) {
        HycSyncConfig config = findConfigEntity(enterpriseId).orElse(null);
        if (config == null) {
            HycSyncConfig defaults = new HycSyncConfig();
            defaults.setEnterpriseId(enterpriseId);
            return toView(defaults);
        }
        return toView(config);
    }

    @Transactional(rollbackFor = Exception.class)
    public HycConfigView saveConfig(int enterpriseId, HycConfigSaveRequest request) {
        if (request == null) {
            throw new HycBoundaryException("INVALID_CONFIG", "Config payload must not be null");
        }
        HycSyncConfig existing = configMapper.selectOne(new LambdaQueryWrapper<HycSyncConfig>()
                .eq(HycSyncConfig::getEnterpriseId, enterpriseId).last("FOR UPDATE"));

        HycAdapterMode adapterMode = validator.validateAdapterMode(
                request.adapterMode() != null ? request.adapterMode() : "REAL"
        );
        String baseUrl = validator.validateBaseUrl(request.baseUrl(), adapterMode);
        String bookId = validator.validateBookId(request.bookId());
        String appKey = validator.validateRequiredText(request.appKey(), "appKey");
        HycTokenMode tokenMode = validator.validateTokenMode(request.tokenMode());
        String protocol = validator.validateProtocol(request.protocol(), baseUrl);
        int timeoutMs = validator.validateTimeoutMs(request.timeoutMs() != null ? request.timeoutMs() : 10000);
        int maxRetries = validator.validateMaxRetries(request.maxRetries() != null ? request.maxRetries() : 3);
        String masterCron = validator.validateCron(
                request.masterCron() != null ? request.masterCron() : "0 */30 * * * ?",
                "masterCron"
        );
        String orderCron = validator.validateCron(
                request.orderCron() != null ? request.orderCron() : "0 */5 * * * ?",
                "orderCron"
        );
        String outboundCron = validator.validateCron(
                request.outboundCron() != null ? request.outboundCron() : "0 */2 * * * ?",
                "outboundCron"
        );
        Date outboundEnabledFrom = parseDateTime(request.outboundEnabledFrom(), "outboundEnabledFrom");

        boolean sameEndpoint = existing != null && sameEndpoint(baseUrl, existing.getBaseUrl());
        if (adapterMode == HycAdapterMode.REAL && configMapper.selectCount(new LambdaQueryWrapper<HycSyncConfig>()
                .eq(HycSyncConfig::getAdapterMode, "REAL").eq(HycSyncConfig::getAppKey, appKey)
                .eq(HycSyncConfig::getBookId, bookId).ne(HycSyncConfig::getEnterpriseId, enterpriseId)) > 0) {
            throw new HycBoundaryException("DUPLICATE_AUTH", "This application and book are already bound");
        }
        String encryptedSecret = resolveEncryptedSecret(request.appSecret(), sameEndpoint && appKey.equals(existing.getAppKey()), existing);
        CredentialResolution certificate = resolveCredential(request.certificate(),
                Boolean.TRUE.equals(request.clearCertificate()), request.appKey(), sameEndpoint, existing != null && appKey.equals(existing.getAppKey()),
                existing == null ? null : existing.getCertificateEncrypted(), "certificate");
        CredentialResolution encryptKey = resolveEncryptKey(request.encryptKey(),
                Boolean.TRUE.equals(request.clearEncryptKey()), sameEndpoint && appKey.equals(existing.getAppKey()) ? existing : null);
        CredentialResolution openToken = resolveCredential(request.openToken(),
                Boolean.TRUE.equals(request.clearOpenToken()), request.appKey(), sameEndpoint, existing != null && appKey.equals(existing.getAppKey()),
                existing == null ? null : existing.getOpenTokenEncrypted(), "openToken");

        boolean secretChanged = !java.util.Objects.equals(encryptedSecret,
                existing == null ? null : existing.getAppSecretEncrypted());
        boolean credentialsChanged = existing == null || secretChanged || !sameEndpoint
                || !tokenMode.name().equals(existing.getTokenMode())
                || !java.util.Objects.equals(appKey, existing.getAppKey())
                || !java.util.Objects.equals(certificate.encrypted(), existing.getCertificateEncrypted())
                || !java.util.Objects.equals(encryptKey.encrypted(), existing.getEncryptKeyEncrypted())
                || !java.util.Objects.equals(openToken.encrypted(), existing.getOpenTokenEncrypted());

        HycSyncConfig target = existing != null ? existing : new HycSyncConfig();
        target.setEnterpriseId(enterpriseId);
        target.setBaseUrl(baseUrl);
        target.setBookId(bookId);
        target.setAppKey(appKey);
        target.setAppSecretEncrypted(encryptedSecret);
        target.setTokenMode(tokenMode.name());
        target.setCertificateEncrypted(certificate.encrypted());
        target.setEncryptKeyEncrypted(encryptKey.encrypted());
        target.setOpenTokenEncrypted(openToken.encrypted());
        target.setAdapterMode(adapterMode.name());
        target.setProtocol(protocol);
        target.setTimeoutMs(timeoutMs);
        target.setMaxRetries(maxRetries);
        target.setEnabled(Boolean.TRUE.equals(request.enabled()));
        target.setSyncGoods(request.syncGoods() == null ? Boolean.TRUE : request.syncGoods());
        target.setSyncSupplier(request.syncSupplier() == null ? Boolean.TRUE : request.syncSupplier());
        target.setSyncWarehouse(request.syncWarehouse() == null ? Boolean.TRUE : request.syncWarehouse());
        target.setSyncCustomer(request.syncCustomer() == null ? Boolean.TRUE : request.syncCustomer());
        target.setSyncSaleOrder(request.syncSaleOrder() == null ? Boolean.TRUE : request.syncSaleOrder());
        // Never defaults to true: enabling real auth must not start pushing historical outbounds.
        target.setSyncSaleOutbound(Boolean.TRUE.equals(request.syncSaleOutbound()));
        target.setOutboundEnabledFrom(outboundEnabledFrom);
        target.setMasterCron(masterCron);
        target.setOrderCron(orderCron);
        target.setOutboundCron(outboundCron);

        if (adapterMode == HycAdapterMode.REAL && Boolean.TRUE.equals(target.getEnabled())) {
            tokenProvider.requireConfigured(toConnectionSpec(target));
            if (Boolean.TRUE.equals(target.getSyncSaleOutbound()) && outboundEnabledFrom == null) {
                throw new HycBoundaryException("OUTBOUND_START_NOT_SET", "Set the write-back activation time");
            }
        }
        if (credentialsChanged) {
            long nextVersion = (existing == null || existing.getCredentialVersion() == null
                    ? 0L : existing.getCredentialVersion()) + 1L;
            target.setCredentialVersion(nextVersion);
            if (existing != null) {
                // The old authorization relationship is void: tickets and tokens of the previous
                // credentials must never be reused (even more so when the appKey changed).
                authStateService.resetState(enterpriseId);
            }
        }

        if (existing == null) {
            configMapper.insert(target);
        } else {
            configMapper.updateById(target);
        }
        return toView(target);
    }

    private record CredentialResolution(String encrypted) {
    }

    /**
     * Four-stage connection test: config validation → token → book diagnosis → product probe.
     * Unsaved override credentials are ephemeral: {@code hyc_auth_state} is never written and the
     * saved secrets are not sent to a different endpoint.
     */
    public HycConnectionTestResult testConnection(int enterpriseId, HycConfigTestRequest override) {
        HycSyncConfig saved = findConfigEntity(enterpriseId).orElse(null);
        boolean credentialOverride = override != null && (notBlank(override.appSecret())
                || notBlank(override.certificate()) || notBlank(override.encryptKey()) || notBlank(override.openToken()));

        String baseUrlRaw = firstNonBlank(override != null ? override.baseUrl() : null, saved != null ? saved.getBaseUrl() : null);
        String bookIdRaw = firstNonBlank(override != null ? override.bookId() : null, saved != null ? saved.getBookId() : null);
        String appKeyRaw = firstNonBlank(override != null ? override.appKey() : null, saved != null ? saved.getAppKey() : null);
        String adapterRaw = firstNonBlank(
                override != null ? override.adapterMode() : null,
                saved != null ? saved.getAdapterMode() : "REAL"
        );
        String tokenModeRaw = firstNonBlank(override != null ? override.tokenMode() : null,
                saved != null ? saved.getTokenMode() : null);
        Integer timeoutRaw = override != null && override.timeoutMs() != null
                ? override.timeoutMs()
                : (saved != null ? saved.getTimeoutMs() : 10000);
        Integer retriesRaw = override != null && override.maxRetries() != null
                ? override.maxRetries()
                : (saved != null ? saved.getMaxRetries() : 3);

        HycAdapterMode mode = validator.validateAdapterMode(adapterRaw);
        String baseUrl = validator.validateBaseUrl(baseUrlRaw, mode);
        if (override != null && notBlank(override.protocol())) validator.validateProtocol(override.protocol(), baseUrl);
        String bookId = validator.validateBookId(bookIdRaw);
        String appKey = validator.validateRequiredText(appKeyRaw, "appKey");
        HycTokenMode tokenMode = validator.validateTokenMode(tokenModeRaw);
        int timeoutMs = validator.validateTimeoutMs(timeoutRaw);
        int maxRetries = validator.validateMaxRetries(retriesRaw);

        boolean sameEndpoint = saved != null && sameEndpoint(baseUrl, saved.getBaseUrl());
        boolean sameApp = saved != null && appKey.equals(saved.getAppKey());

        if (saved != null && !sameApp && (override == null || !notBlank(override.appSecret()) || cipher.isMaskedPlaceholder(override.appSecret()))) {
            throw new HycBoundaryException("SECRET_REQUIRED_FOR_NEW_APP", "Re-enter appSecret for the new application");
        }
        String plainSecret = resolvePlainSecretForTest(override != null ? override.appSecret() : null, baseUrl, saved);
        String certificate = resolvePlainForTest(override != null ? override.certificate() : null,
                sameEndpoint && sameApp, saved == null ? null : saved.getCertificateEncrypted(), "certificate");
        String encryptKey = resolvePlainForTest(override != null ? override.encryptKey() : null,
                sameApp, saved == null ? null : saved.getEncryptKeyEncrypted(), "encryptKey");
        String openToken = resolvePlainForTest(override != null ? override.openToken() : null,
                sameEndpoint && sameApp, saved == null ? null : saved.getOpenTokenEncrypted(), "openToken");

        HycConnectionSpec spec = new HycConnectionSpec(
                enterpriseId, baseUrl, bookId, appKey, plainSecret, mode, timeoutMs, maxRetries,
                tokenMode, certificate, encryptKey, openToken,
                !sameEndpoint || !sameApp ? -1L : saved.getCredentialVersion(),
                credentialOverride || !sameEndpoint || !sameApp || !bookId.equals(saved.getBookId())
                        || !mode.name().equals(saved.getAdapterMode()) || !tokenMode.name().equals(saved.getTokenMode())
        );
        return clientRouter.route(mode).testConnection(spec);
    }

    public HycConnectionSpec toConnectionSpec(HycSyncConfig config) {
        HycAdapterMode adapter = validator.validateAdapterMode(config.getAdapterMode());
        validator.validateBaseUrl(config.getBaseUrl(), adapter);
        validator.validateBookId(config.getBookId());
        return new HycConnectionSpec(
                config.getEnterpriseId(),
                config.getBaseUrl(),
                config.getBookId(),
                config.getAppKey(),
                cipher.decrypt(config.getAppSecretEncrypted()),
                HycAdapterMode.parse(config.getAdapterMode()),
                config.getTimeoutMs(),
                config.getMaxRetries(),
                HycTokenMode.parseOrDefault(config.getTokenMode(), HycTokenMode.AUTO),
                decryptOrNull(config.getCertificateEncrypted()),
                decryptOrNull(config.getEncryptKeyEncrypted()),
                decryptOrNull(config.getOpenTokenEncrypted()),
                config.getCredentialVersion() == null ? 0L : config.getCredentialVersion(),
                false
        );
    }

    public HycAuthStatusView authStatus(int enterpriseId) {
        HycSyncConfig config = findConfigEntity(enterpriseId).orElse(null);
        if (config == null) {
            return new HycAuthStatusView(enterpriseId, HycTokenMode.AUTO.name(), false,
                    "尚未保存好业财同步配置", false, false, false, 0L,
                    null, false, null, null, false, null, false, null, null, false,
                    null, null, TICKET_CALLBACK_PATH);
        }
        HycTokenMode mode = HycTokenMode.parseOrDefault(config.getTokenMode(), HycTokenMode.AUTO);
        HycConnectionSpec spec = toConnectionSpec(config);
        String configHint = null;
        HycTokenMode effective = mode;
        try {
            tokenProvider.requireConfigured(spec);
            effective = tokenProvider.resolveMode(spec);
        } catch (HycBoundaryException ex) {
            configHint = ex.getMessage();
        }
        HycAuthState state = authStateService.findMatching(enterpriseId, config.getAppKey(),
                config.getCredentialVersion() == null ? 0L : config.getCredentialVersion()).orElse(null);
        Instant now = Instant.now();
        boolean ticketFresh = HycAuthStateService.ticketFresh(state, now);
        boolean accessValid = HycAuthStateService.accessValid(state, now);
        boolean refreshValid = HycAuthStateService.refreshValid(state, now);
        boolean configComplete = configHint == null;
        boolean ready;
        if (!configComplete) {
            ready = false;
        } else if (effective == HycTokenMode.STATIC) {
            ready = notBlank(spec.openToken());
        } else if (effective == HycTokenMode.TICKET) {
            ready = accessValid || refreshValid || ticketFresh;
        } else {
            ready = true;
        }
        return new HycAuthStatusView(
                enterpriseId,
                effective.name(),
                configComplete,
                configHint,
                notBlank(spec.certificate()),
                notBlank(spec.encryptKey()),
                notBlank(spec.openToken()),
                config.getCredentialVersion() == null ? 0L : config.getCredentialVersion(),
                state == null ? null : state.getTicketAt(),
                ticketFresh,
                state == null ? null : state.getTicketMessageId(),
                state == null ? null : state.getAccessUntil(),
                accessValid,
                state == null ? null : state.getRefreshUntil(),
                refreshValid,
                state == null ? null : state.getOrgId(),
                state == null ? null : state.getUserId(),
                ready,
                state == null ? null : state.getLastErrorCode(),
                state == null ? null : state.getLastErrorAt(),
                TICKET_CALLBACK_PATH
        );
    }

    /** Asks the platform to push a fresh appTicket right away (Token security level "high"). */
    public HycResendTicketResult resendTicket(int enterpriseId) {
        HycSyncConfig config = requireConfigEntity(enterpriseId);
        HycConnectionSpec spec = toConnectionSpec(config);
        validator.validateBaseUrl(spec.baseUrl(), HycAdapterMode.REAL);
        if (spec.adapterMode() != HycAdapterMode.REAL) throw new HycBoundaryException("FAKE_MODE", "FAKE cannot request ticket pushes");
        HycHttp.HttpReply reply;
        try {
            reply = authProtocol.resendTicket(spec);
        } catch (HycSyncException ex) {
            return new HycResendTicketResult(false, ex.getCode(), "请求畅捷通重推 appTicket 失败: " + ex.getCode());
        }
        String code = null;

        try {
            com.fasterxml.jackson.databind.JsonNode root = OBJECT_MAPPER.readTree(reply.body());
            code = root.path("code").asText(null);
            code = com.lans.scm.hycsync.boundary.ChanjetWireParser.normalizedCode(code);
        } catch (Exception ignored) {
            // unreadable body: report the HTTP status only
        }
        boolean ok = reply.is2xx() && "200".equals(code);
        return new HycResendTicketResult(ok, code == null ? "HTTP_" + reply.status() : code,
                ok ? "已触发重推，请等待平台推送（通常数秒内到达）" : "畅捷通未接受重推请求: "
                        + (code == null ? "HTTP " + reply.status() : code));
    }

    private static final com.fasterxml.jackson.databind.ObjectMapper OBJECT_MAPPER =
            new com.fasterxml.jackson.databind.ObjectMapper();

    public void touchLastSyncAt(int enterpriseId, HycBizType bizType, Date at) {
        LambdaUpdateWrapper<HycSyncConfig> update = new LambdaUpdateWrapper<HycSyncConfig>()
                .eq(HycSyncConfig::getEnterpriseId, enterpriseId);
        switch (bizType) {
            case GOODS -> update.set(HycSyncConfig::getLastGoodsSyncAt, at);
            case SUPPLIER -> update.set(HycSyncConfig::getLastSupplierSyncAt, at);
            case WAREHOUSE -> update.set(HycSyncConfig::getLastWarehouseSyncAt, at);
            case CUSTOMER -> update.set(HycSyncConfig::getLastCustomerSyncAt, at);
            case SALE_ORDER -> update.set(HycSyncConfig::getLastOrderSyncAt, at);
            case SALE_OUTBOUND -> update.set(HycSyncConfig::getLastOutboundSyncAt, at);
        }
        configMapper.update(null, update);
    }

    public List<HycFieldMapping> listMappings(int enterpriseId, String mappingType) {
        LambdaQueryWrapper<HycFieldMapping> wrapper = new LambdaQueryWrapper<HycFieldMapping>()
                .eq(HycFieldMapping::getEnterpriseId, enterpriseId)
                .orderByAsc(HycFieldMapping::getMappingType)
                .orderByAsc(HycFieldMapping::getId);
        if (mappingType != null && !mappingType.isBlank()) {
            HycMappingType parsed = HycMappingType.parse(mappingType);
            wrapper.eq(HycFieldMapping::getMappingType, parsed.name());
        }
        return mappingMapper.selectList(wrapper);
    }

    /**
     * Saves one mapping row atomically. Every step (sibling default reset,
     * duplicate-key guard, insert/update) runs in one transaction, and the
     * sibling rows of the same mapping type are row-locked first so concurrent
     * default changes for one tenant are serialized.
     *
     * @throws HycBoundaryException {@code MAPPING_NOT_FOUND} when an explicit id
     *                               does not belong to the tenant (never falls
     *                               back to another row);
     *                               {@code DUPLICATE_MAPPING_KEY} when another
     *                               row of the same type already owns the
     *                               normalized key.
     */
    @Transactional(rollbackFor = Exception.class)
    public HycFieldMapping saveMapping(int enterpriseId, HycMappingSaveRequest request) {
        if (request == null) {
            throw new HycBoundaryException("INVALID_MAPPING", "Mapping payload must not be null");
        }
        validator.validateMapping(request.mappingType(), request.hycKey(), request.lansValue());
        HycMappingType type = HycMappingType.parse(request.mappingType());
        String hycKey = request.hycKey().trim();
        String lansValue = normalizeLansValue(type, request.lansValue());

        List<HycFieldMapping> siblings = mappingMapper.selectList(new LambdaQueryWrapper<HycFieldMapping>()
                .eq(HycFieldMapping::getEnterpriseId, enterpriseId)
                .eq(HycFieldMapping::getMappingType, type.name())
                .orderByAsc(HycFieldMapping::getId)
                .last("FOR UPDATE"));

        HycFieldMapping existing = null;
        if (request.id() != null) {
            existing = siblings.stream()
                    .filter(row -> request.id().equals(row.getId()))
                    .findFirst()
                    .orElseThrow(() -> new HycBoundaryException(
                            "MAPPING_NOT_FOUND",
                            "Mapping not found for id=" + request.id() + " in enterpriseId=" + enterpriseId
                    ));
        } else {
            existing = siblings.stream()
                    .filter(row -> hycKey.equals(trimToNull(row.getHycKey())))
                    .findFirst()
                    .orElse(null);
        }
        for (HycFieldMapping sibling : siblings) {
            if (sibling != existing && hycKey.equals(trimToNull(sibling.getHycKey()))) {
                throw new HycBoundaryException(
                        "DUPLICATE_MAPPING_KEY",
                        "Another " + type + " mapping already owns hycKey=" + hycKey
                                + " (id=" + sibling.getId() + ") in enterpriseId=" + enterpriseId
                );
            }
        }

        HycFieldMapping target = existing != null ? existing : new HycFieldMapping();
        target.setEnterpriseId(enterpriseId);
        target.setMappingType(type.name());
        target.setHycKey(hycKey);
        target.setLansValue(lansValue);
        target.setLansLabel(request.lansLabel());
        target.setIsDefault(Boolean.TRUE.equals(request.isDefault()));
        target.setEnabled(request.enabled() == null ? Boolean.TRUE : request.enabled());
        target.setRemark(request.remark());

        // Keep at most one effective (enabled) default row per mapping type:
        // before saving a new default row, clear isDefault on all sibling rows.
        if (Boolean.TRUE.equals(target.getIsDefault()) && Boolean.TRUE.equals(target.getEnabled())) {
            LambdaUpdateWrapper<HycFieldMapping> clearDefaults = new LambdaUpdateWrapper<HycFieldMapping>()
                    .eq(HycFieldMapping::getEnterpriseId, enterpriseId)
                    .eq(HycFieldMapping::getMappingType, type.name())
                    .set(HycFieldMapping::getIsDefault, false);
            if (target.getId() != null) {
                clearDefaults.ne(HycFieldMapping::getId, target.getId());
            }
            mappingMapper.update(null, clearDefaults);
        }

        if (existing == null) {
            mappingMapper.insert(target);
        } else {
            mappingMapper.updateById(target);
        }
        return target;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizeLansValue(HycMappingType type, String rawValue) {
        String trimmed = rawValue.trim();
        return switch (type) {
            case GOODS_USAGE -> {
                StringBuilder normalized = new StringBuilder();
                for (String segment : trimmed.split(",", -1)) {
                    if (normalized.length() > 0) {
                        normalized.append(',');
                    }
                    normalized.append(segment.trim());
                }
                yield normalized.toString();
            }
            case ORDER_STATUS -> trimmed.toUpperCase(Locale.ROOT);
            default -> trimmed;
        };
    }

    public boolean deleteMapping(int enterpriseId, Long id) {
        if (id == null) {
            throw new HycBoundaryException("INVALID_MAPPING", "Mapping id is required");
        }
        mappingMapper.delete(new LambdaQueryWrapper<HycFieldMapping>()
                .eq(HycFieldMapping::getEnterpriseId, enterpriseId)
                .eq(HycFieldMapping::getId, id));
        return true;
    }

    public HycMappingTable loadMappingTable(int enterpriseId) {
        // Load every mapping row (enabled and disabled) so that disabled rows can
        // block the built-in defaults instead of being silently ignored. Rows are
        // ordered by id so that resolution among same-type rows is deterministic.
        List<HycFieldMapping> rows = mappingMapper.selectList(new LambdaQueryWrapper<HycFieldMapping>()
                .eq(HycFieldMapping::getEnterpriseId, enterpriseId)
                .orderByAsc(HycFieldMapping::getMappingType)
                .orderByAsc(HycFieldMapping::getId));
        List<HycMappingTable.Rule> rules = rows.stream()
                .map(row -> new HycMappingTable.Rule(
                        HycMappingType.parse(row.getMappingType()),
                        row.getHycKey(),
                        row.getLansValue(),
                        Boolean.TRUE.equals(row.getEnabled()),
                        Boolean.TRUE.equals(row.getIsDefault())
                ))
                .toList();
        return HycMappingTable.withOverrides(rules);
    }

    // ------------------------------------------------------------------ secret resolution

    private String resolveEncryptedSecret(String inputSecret, boolean sameEndpoint, HycSyncConfig existing) {
        boolean blankOrMasked = inputSecret == null || inputSecret.isBlank() || cipher.isMaskedPlaceholder(inputSecret);
        if (blankOrMasked) {
            if (existing != null && existing.getAppSecretEncrypted() != null && !existing.getAppSecretEncrypted().isBlank()) {
                if (!sameEndpoint) {
                    throw new HycBoundaryException(
                            "SECRET_REQUIRED_FOR_NEW_URL",
                            "appSecret must be re-entered when changing baseUrl"
                    );
                }
                return existing.getAppSecretEncrypted();
            }
            throw new HycBoundaryException("INVALID_CONFIG", "appSecret is required when creating HYC configuration");
        }
        if (sameEndpoint && existing != null && inputSecret.trim().equals(decryptOrNull(existing.getAppSecretEncrypted()))) {
            return existing.getAppSecretEncrypted();
        }
        return cipher.encrypt(inputSecret.trim());
    }

    /**
     * Blank or masked input keeps the stored ciphertext (only for the same endpoint + app);
     * the explicit clear flag drops it; anything else is encrypted.
     */
    private CredentialResolution resolveCredential(String input, boolean clear, String appKey, boolean sameEndpoint,
                                                   boolean sameApp, String stored, String fieldName) {
        if (clear) {
            return new CredentialResolution(null);
        }
        boolean blankOrMasked = input == null || input.isBlank() || cipher.isMaskedPlaceholder(input);
        if (blankOrMasked) {
            if (stored != null && !stored.isBlank() && !(sameEndpoint && sameApp)) {
                throw new HycBoundaryException(
                        "SECRET_REQUIRED_FOR_NEW_URL",
                        fieldName + " must be re-entered when changing baseUrl or appKey"
                );
            }
            return new CredentialResolution(stored == null || stored.isBlank() ? null : stored);
        }
        if (sameApp && sameEndpoint && input.trim().equals(decryptOrNull(stored))) return new CredentialResolution(stored);
        return new CredentialResolution(cipher.encrypt(input.trim()));
    }

    private CredentialResolution resolveEncryptKey(String input, boolean clear, HycSyncConfig existing) {
        if (clear) {
            return new CredentialResolution(null);
        }
        if (input == null || input.isBlank() || cipher.isMaskedPlaceholder(input)) {
            String stored = existing == null ? null : existing.getEncryptKeyEncrypted();
            return new CredentialResolution(stored == null || stored.isBlank() ? null : stored);
        }
        String key = validator.validateEncryptKey(input);
        if (existing != null && key.equals(decryptOrNull(existing.getEncryptKeyEncrypted()))) {
            return new CredentialResolution(existing.getEncryptKeyEncrypted());
        }
        return new CredentialResolution(cipher.encrypt(key));
    }

    private String resolvePlainSecretForTest(String overrideSecret, String targetBaseUrl, HycSyncConfig saved) {
        if (overrideSecret != null && !overrideSecret.isBlank() && !cipher.isMaskedPlaceholder(overrideSecret)) {
            return overrideSecret.trim();
        }
        if (saved != null && saved.getAppSecretEncrypted() != null && !saved.getAppSecretEncrypted().isBlank()) {
            if (!sameEndpoint(targetBaseUrl, saved.getBaseUrl())) {
                throw new HycBoundaryException(
                        "SECRET_REQUIRED_FOR_NEW_URL",
                        "appSecret must be supplied when testing a different baseUrl"
                );
            }
            return cipher.decrypt(saved.getAppSecretEncrypted());
        }
        throw new HycBoundaryException("INVALID_CONFIG", "appSecret is required to test HYC connection");
    }

    private String resolvePlainForTest(String overrideValue, boolean mayReuseSaved, String stored, String fieldName) {
        if (overrideValue != null && !overrideValue.isBlank() && !cipher.isMaskedPlaceholder(overrideValue)) {
            return "encryptKey".equals(fieldName) ? validator.validateEncryptKey(overrideValue) : overrideValue.trim();
        }
        if (stored != null && !stored.isBlank()) {
            if (!mayReuseSaved) {
                throw new HycBoundaryException(
                        "SECRET_REQUIRED_FOR_NEW_URL",
                        fieldName + " must be supplied when testing a different baseUrl or appKey"
                );
            }
            return cipher.decrypt(stored);
        }
        return null;
    }

    private String decryptOrNull(String encrypted) {
        return encrypted == null || encrypted.isBlank() ? null : cipher.decrypt(encrypted);
    }

    private boolean sameEndpoint(String left, String right) {
        if (left == null || right == null) {
            return false;
        }
        try {
            URI leftUri = URI.create(left.trim());
            URI rightUri = URI.create(right.trim());
            if (leftUri.getScheme() == null || rightUri.getScheme() == null
                    || leftUri.getHost() == null || rightUri.getHost() == null) {
                return false;
            }
            if (!leftUri.getScheme().equalsIgnoreCase(rightUri.getScheme())) {
                return false;
            }
            if (!leftUri.getHost().equalsIgnoreCase(rightUri.getHost())) {
                return false;
            }
            if (effectivePort(leftUri) != effectivePort(rightUri)) {
                return false;
            }
            String leftPath = normalizePath(leftUri.getRawPath());
            String rightPath = normalizePath(rightUri.getRawPath());
            return leftPath.equals(rightPath)
                    && java.util.Objects.equals(leftUri.getRawQuery(), rightUri.getRawQuery());
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private int effectivePort(URI uri) {
        if (uri.getPort() != -1) {
            return uri.getPort();
        }
        return "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }

    private String normalizePath(String rawPath) {
        if (rawPath == null || rawPath.isEmpty()) {
            return "";
        }
        return rawPath.replaceAll("/+$", "");
    }

    private static Date parseDateTime(String raw, String fieldName) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        try {
            if (trimmed.length() == 10) {
                return Date.from(java.time.LocalDate.parse(trimmed)
                        .atStartOfDay(java.time.ZoneId.of("Asia/Shanghai")).toInstant());
            }
            if (trimmed.length() == 16) {
                return Date.from(java.time.LocalDateTime.parse(trimmed, new java.time.format.DateTimeFormatterBuilder()
                        .appendPattern("yyyy-MM-dd HH:mm").toFormatter())
                        .atZone(java.time.ZoneId.of("Asia/Shanghai")).toInstant());
            }
            return new SimpleDateFormat(DATE_TIME_FORMAT).parse(trimmed);
        } catch (ParseException | java.time.DateTimeException ex) {
            throw new HycBoundaryException("INVALID_CONFIG", fieldName + " must be yyyy-MM-dd[ HH:mm[:ss]]");
        }
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }

    private String firstNonBlank(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) {
            return primary;
        }
        return fallback;
    }

    private HycConfigView toView(HycSyncConfig config) {
        boolean hasSecret = notBlank(config.getAppSecretEncrypted());
        String secretMasked = hasSecret ? "****" : "";
        boolean hasCertificate = notBlank(config.getCertificateEncrypted());
        String certificateMasked = hasCertificate ? "****" : "";
        boolean hasEncryptKey = notBlank(config.getEncryptKeyEncrypted());
        String encryptKeyMasked = hasEncryptKey ? "****" : "";
        boolean hasOpenToken = notBlank(config.getOpenTokenEncrypted());
        String openTokenMasked = hasOpenToken ? "****" : "";
        return new HycConfigView(
                config.getId(),
                config.getEnterpriseId(),
                config.getBaseUrl(),
                config.getBookId(),
                config.getAppKey(),
                secretMasked,
                hasSecret,
                config.getAdapterMode(),
                config.getProtocol(),
                config.getTimeoutMs(),
                config.getMaxRetries(),
                config.getTokenMode(),
                hasCertificate,
                certificateMasked,
                hasEncryptKey,
                encryptKeyMasked,
                hasOpenToken,
                openTokenMasked,
                config.getCredentialVersion(),
                config.getOutboundEnabledFrom(),
                config.getEnabled(),
                config.getSyncGoods(),
                config.getSyncSupplier(),
                config.getSyncWarehouse(),
                config.getSyncCustomer(),
                config.getSyncSaleOrder(),
                Boolean.TRUE.equals(config.getSyncSaleOutbound()),
                config.getMasterCron(),
                config.getOrderCron(),
                config.getOutboundCron(),
                config.getLastGoodsSyncAt(),
                config.getLastSupplierSyncAt(),
                config.getLastWarehouseSyncAt(),
                config.getLastCustomerSyncAt(),
                config.getLastOrderSyncAt(),
                config.getLastOutboundSyncAt(),
                TICKET_CALLBACK_PATH
        );
    }
}
