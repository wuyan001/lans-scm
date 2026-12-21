package com.lans.scm.hycsync.model;

/**
 * Unified token model produced by the two independent Chanjet parsers
 * (selfBuiltApp/generateToken and auth/v2/refreshToken).
 */
public record HycToken(
        String accessToken,
        long expiresIn,
        String refreshToken,
        long refreshExpiresIn,
        String orgId,
        String userId
) {
    @Override public String toString() { return "HycToken[redacted]"; }

}
