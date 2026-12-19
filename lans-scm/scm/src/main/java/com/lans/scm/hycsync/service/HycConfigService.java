package com.lans.scm.hycsync.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lans.scm.hycsync.adapter.HycClientRouter;
import com.lans.scm.hycsync.boundary.HycConfigValidator;
import com.lans.scm.hycsync.crypto.HycSecretCipher;
import com.lans.scm.hycsync.entity.HycFieldMapping;
import com.lans.scm.hycsync.entity.HycSyncConfig;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.mapping.HycMappingTable;
import com.lans.scm.hycsync.mapper.HycFieldMappingMapper;
import com.lans.scm.hycsync.mapper.HycSyncConfigMapper;
import com.lans.scm.hycsync.model.*;
import com.lans.scm.hycsync.web.HycWebDto.HycConfigSaveRequest;
import com.lans.scm.hycsync.web.HycWebDto.HycConfigTestRequest;
import com.lans.scm.hycsync.web.HycWebDto.HycConfigView;
import com.lans.scm.hycsync.web.HycWebDto.HycMappingSaveRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class HycConfigService {
    private final HycSyncConfigMapper configMapper;
    private final HycFieldMappingMapper mappingMapper;
    private final HycConfigValidator validator;
    private final HycSecretCipher cipher;
    private final HycClientRouter clientRouter;

    public HycConfigService(
            HycSyncConfigMapper configMapper,
            HycFieldMappingMapper mappingMapper,
            HycConfigValidator validator,
            HycSecretCipher cipher,
            HycClientRouter clientRouter
    ) {
        this.configMapper = configMapper;
        this.mappingMapper = mappingMapper;
        this.validator = validator;
        this.cipher = cipher;
        this.clientRouter = clientRouter;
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

    public HycConfigView getConfigView(int enterpriseId) {
        HycSyncConfig config = findConfigEntity(enterpriseId).orElse(null);
        if (config == null) {
            HycSyncConfig defaults = new HycSyncConfig();
            defaults.setEnterpriseId(enterpriseId);
            return toView(defaults, "", false);
        }
        boolean hasSecret = config.getAppSecretEncrypted() != null && !config.getAppSecretEncrypted().isBlank();
        String masked = hasSecret ? cipher.mask(cipher.decrypt(config.getAppSecretEncrypted())) : "";
        return toView(config, masked, hasSecret);
    }

    public HycConfigView saveConfig(int enterpriseId, HycConfigSaveRequest request) {
        if (request == null) {
            throw new HycBoundaryException("INVALID_CONFIG", "Config payload must not be null");
        }
        HycSyncConfig existing = findConfigEntity(enterpriseId).orElse(null);

        String baseUrl = validator.validateBaseUrl(request.baseUrl());
        String bookId = validator.validateRequiredText(request.bookId(), "bookId");
        String appKey = validator.validateRequiredText(request.appKey(), "appKey");
        HycAdapterMode adapterMode = validator.validateAdapterMode(
                request.adapterMode() != null ? request.adapterMode() : "REAL"
        );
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

        String encryptedSecret = resolveEncryptedSecret(request.appSecret(), baseUrl, existing);

        HycSyncConfig target = existing != null ? existing : new HycSyncConfig();
        target.setEnterpriseId(enterpriseId);
        target.setBaseUrl(baseUrl);
        target.setBookId(bookId);
        target.setAppKey(appKey);
        target.setAppSecretEncrypted(encryptedSecret);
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
        target.setSyncSaleOutbound(request.syncSaleOutbound() == null ? Boolean.TRUE : request.syncSaleOutbound());
        target.setMasterCron(masterCron);
        target.setOrderCron(orderCron);
        target.setOutboundCron(outboundCron);

        if (existing == null) {
            configMapper.insert(target);
        } else {
            configMapper.updateById(target);
        }
        String masked = cipher.mask(cipher.decrypt(encryptedSecret));
        return toView(target, masked, true);
    }

    public HycConnectionTestResult testConnection(int enterpriseId, HycConfigTestRequest override) {
        HycSyncConfig saved = findConfigEntity(enterpriseId).orElse(null);

        String baseUrlRaw = firstNonBlank(override != null ? override.baseUrl() : null, saved != null ? saved.getBaseUrl() : null);
        String bookIdRaw = firstNonBlank(override != null ? override.bookId() : null, saved != null ? saved.getBookId() : null);
        String appKeyRaw = firstNonBlank(override != null ? override.appKey() : null, saved != null ? saved.getAppKey() : null);
        String adapterRaw = firstNonBlank(
                override != null ? override.adapterMode() : null,
                saved != null ? saved.getAdapterMode() : "REAL"
        );
        Integer timeoutRaw = override != null && override.timeoutMs() != null
                ? override.timeoutMs()
                : (saved != null ? saved.getTimeoutMs() : 10000);
        Integer retriesRaw = override != null && override.maxRetries() != null
                ? override.maxRetries()
                : (saved != null ? saved.getMaxRetries() : 3);

        String baseUrl = validator.validateBaseUrl(baseUrlRaw);
        String bookId = validator.validateRequiredText(bookIdRaw, "bookId");
        String appKey = validator.validateRequiredText(appKeyRaw, "appKey");
        HycAdapterMode mode = validator.validateAdapterMode(adapterRaw);
        int timeoutMs = validator.validateTimeoutMs(timeoutRaw);
        int maxRetries = validator.validateMaxRetries(retriesRaw);

        String plainSecret = resolvePlainSecretForTest(override != null ? override.appSecret() : null, baseUrl, saved);
        HycConnectionSpec spec = new HycConnectionSpec(baseUrl, bookId, appKey, plainSecret, mode, timeoutMs, maxRetries);
        return clientRouter.route(mode).testConnection(spec);
    }

    public HycConnectionSpec toConnectionSpec(HycSyncConfig config) {
        return new HycConnectionSpec(
                config.getBaseUrl(),
                config.getBookId(),
                config.getAppKey(),
                cipher.decrypt(config.getAppSecretEncrypted()),
                HycAdapterMode.parse(config.getAdapterMode()),
                config.getTimeoutMs(),
                config.getMaxRetries()
        );
    }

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

    private String resolveEncryptedSecret(String inputSecret, String newBaseUrl, HycSyncConfig existing) {
        boolean blankOrMasked = inputSecret == null || inputSecret.isBlank() || cipher.isMaskedPlaceholder(inputSecret);
        if (blankOrMasked) {
            if (existing != null && existing.getAppSecretEncrypted() != null && !existing.getAppSecretEncrypted().isBlank()) {
                if (!sameEndpoint(newBaseUrl, existing.getBaseUrl())) {
                    throw new HycBoundaryException(
                            "SECRET_REQUIRED_FOR_NEW_URL",
                            "appSecret must be re-entered when changing baseUrl"
                    );
                }
                return existing.getAppSecretEncrypted();
            }
            throw new HycBoundaryException("INVALID_CONFIG", "appSecret is required when creating HYC configuration");
        }
        return cipher.encrypt(inputSecret.trim());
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

    private String firstNonBlank(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) {
            return primary;
        }
        return fallback;
    }

    private HycConfigView toView(HycSyncConfig config, String appSecretMasked, boolean hasAppSecret) {
        return new HycConfigView(
                config.getId(),
                config.getEnterpriseId(),
                config.getBaseUrl(),
                config.getBookId(),
                config.getAppKey(),
                appSecretMasked,
                hasAppSecret,
                config.getAdapterMode(),
                config.getProtocol(),
                config.getTimeoutMs(),
                config.getMaxRetries(),
                config.getEnabled(),
                config.getSyncGoods(),
                config.getSyncSupplier(),
                config.getSyncWarehouse(),
                config.getSyncCustomer(),
                config.getSyncSaleOrder(),
                config.getSyncSaleOutbound(),
                config.getMasterCron(),
                config.getOrderCron(),
                config.getOutboundCron(),
                config.getLastGoodsSyncAt(),
                config.getLastSupplierSyncAt(),
                config.getLastWarehouseSyncAt(),
                config.getLastCustomerSyncAt(),
                config.getLastOrderSyncAt(),
                config.getLastOutboundSyncAt()
        );
    }
}
