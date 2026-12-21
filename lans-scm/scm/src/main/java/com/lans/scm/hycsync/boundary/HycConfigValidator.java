package com.lans.scm.hycsync.boundary;

import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.mapping.HycCodeMappings;
import com.lans.scm.hycsync.model.HycAdapterMode;
import com.lans.scm.hycsync.model.HycMappingType;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

@Component
public class HycConfigValidator {
    public static final int MIN_TIMEOUT_MS = 500;
    public static final int MAX_TIMEOUT_MS = 60_000;
    public static final int MIN_RETRIES = 0;
    public static final int MAX_RETRIES = 5;

    public String validateBaseUrl(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new HycBoundaryException("INVALID_BASE_URL", "baseUrl must not be blank");
        }
        String trimmed = baseUrl.trim();
        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException ex) {
            throw new HycBoundaryException("INVALID_BASE_URL", "baseUrl is not a valid URI: " + trimmed, ex);
        }
        String scheme = uri.getScheme();
        if (scheme == null || (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme))) {
            throw new HycBoundaryException("INVALID_BASE_URL", "baseUrl must use http or https scheme");
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new HycBoundaryException("INVALID_BASE_URL", "baseUrl must include a valid host");
        }
        if (uri.getRawUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null) {
            throw new HycBoundaryException("INVALID_BASE_URL", "baseUrl must not contain userInfo, query, or fragment");
        }
        return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }

    public String validateRequiredText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new HycBoundaryException("INVALID_CONFIG", fieldName + " must not be blank");
        }
        return value.trim();
    }

    public int validateTimeoutMs(Integer timeoutMs) {
        if (timeoutMs == null || timeoutMs < MIN_TIMEOUT_MS || timeoutMs > MAX_TIMEOUT_MS) {
            throw new HycBoundaryException(
                    "INVALID_TIMEOUT",
                    "timeoutMs must be between " + MIN_TIMEOUT_MS + " and " + MAX_TIMEOUT_MS
            );
        }
        return timeoutMs;
    }

    public int validateMaxRetries(Integer maxRetries) {
        if (maxRetries == null || maxRetries < MIN_RETRIES || maxRetries > MAX_RETRIES) {
            throw new HycBoundaryException(
                    "INVALID_MAX_RETRIES",
                    "maxRetries must be between " + MIN_RETRIES + " and " + MAX_RETRIES
            );
        }
        return maxRetries;
    }

    public String validateCron(String cron, String fieldName) {
        if (cron == null || cron.isBlank()) {
            throw new HycBoundaryException("INVALID_CRON", fieldName + " must not be blank");
        }
        String trimmed = cron.trim();
        if (!CronExpression.isValidExpression(trimmed)) {
            throw new HycBoundaryException("INVALID_CRON", fieldName + " is not a valid Spring cron expression: " + trimmed);
        }
        return trimmed;
    }

    public HycAdapterMode validateAdapterMode(String adapterMode) {
        return HycAdapterMode.parse(adapterMode);
    }

    public String validateProtocol(String protocol, String validatedBaseUrl) {
        if (protocol == null || protocol.isBlank()) {
            return validatedBaseUrl.toLowerCase(Locale.ROOT).startsWith("https://") ? "HTTPS" : "HTTP";
        }
        String normalized = protocol.trim().toUpperCase(Locale.ROOT);
        if (!"HTTP".equals(normalized) && !"HTTPS".equals(normalized)) {
            throw new HycBoundaryException("INVALID_PROTOCOL", "protocol must be HTTP or HTTPS");
        }
        return normalized;
    }

    public void validateMapping(String mappingType, String hycKey, String lansValue) {
        HycMappingType type = HycMappingType.parse(mappingType);
        String validatedKey = validateRequiredText(hycKey, "hycKey");
        String validatedValue = validateRequiredText(lansValue, "lansValue");
        switch (type) {
            // Integer-coded targets are parsed by the same code the mapper uses,
            // so a saved value can never fail later during synchronization.
            case GOODS_USAGE -> HycCodeMappings.parseCodes(type, validatedValue);
            case SUPPLIER_CLASS -> HycCodeMappings.parseSingleCode(type, validatedValue);
            case ORDER_STATUS -> validateOrderStatusValue(validatedValue);
            case WAREHOUSE_CLASS, UNIT -> {
                // Non-blank text is already guaranteed by validateRequiredText.
            }
        }
    }

    private void validateOrderStatusValue(String value) {
        String normalized = value.toUpperCase(Locale.ROOT);
        if (!"ELIGIBLE".equals(normalized) && !"INELIGIBLE".equals(normalized)) {
            throw new HycBoundaryException(
                    "INVALID_MAPPING_VALUE",
                    "ORDER_STATUS lansValue must be ELIGIBLE or INELIGIBLE: " + value
            );
        }
    }
}
