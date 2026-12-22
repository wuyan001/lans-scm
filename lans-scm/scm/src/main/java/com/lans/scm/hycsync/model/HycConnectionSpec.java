package com.lans.scm.hycsync.model;

/**
 * Connection context handed to the HYC adapter for one tenant.
 *
 * @param enterpriseId     LANS tenant; the authorization state key. {@code null} only for
 *                         ephemeral (unsaved) tests that carry no tenant state.
 * @param tokenMode        how the openToken is obtained
 * @param certificate      plain soft certificate (decrypted just-in-time, never stored here)
 * @param encryptKey       plain message key used to decrypt platform pushes
 * @param openToken        static token (STATIC mode only)
 * @param credentialVersion configuration credential version the authorization state must match
 * @param ephemeral        true when the credentials come from an unsaved "test connection" form:
 *                         nothing is read from or written to {@code hyc_auth_state}
 */
public record HycConnectionSpec(
        Integer enterpriseId,
        String baseUrl,
        String bookId,
        String appKey,
        String appSecret,
        HycAdapterMode adapterMode,
        int timeoutMs,
        int maxRetries,
        HycTokenMode tokenMode,
        String certificate,
        String encryptKey,
        String openToken,
        Long credentialVersion,
        boolean ephemeral
) {
    @Override public String toString() { return "HycConnectionSpec[redacted]"; }

    public HycConnectionSpec {
        tokenMode = tokenMode == null ? HycTokenMode.STATIC : tokenMode;
    }

    public HycConnectionSpec withEphemeral(boolean flag) {
        return new HycConnectionSpec(enterpriseId, baseUrl, bookId, appKey, appSecret, adapterMode, timeoutMs,
                maxRetries, tokenMode, certificate, encryptKey, openToken, credentialVersion, flag);
    }

    public HycConnectionSpec withEnterprise(Integer id) {
        return new HycConnectionSpec(id, baseUrl, bookId, appKey, appSecret, adapterMode, timeoutMs,
                maxRetries, tokenMode, certificate, encryptKey, openToken, credentialVersion, ephemeral);
    }

    public boolean isTicketMode() {
        return tokenMode == HycTokenMode.TICKET;
    }
}
