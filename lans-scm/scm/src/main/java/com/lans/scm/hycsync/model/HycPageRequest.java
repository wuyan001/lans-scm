package com.lans.scm.hycsync.model;

/**
 * @param pageIndex    1-based page number (official {@code pageNo} / {@code page})
 * @param pageSize     page size
 * @param modifiedSince optional incremental watermark, {@code yyyy-MM-dd HH:mm:ss}
 * @param codeFilter   optional single-record filter: official {@code code} for archives,
 *                     {@code voucherCode} for sale orders
 */
public record HycPageRequest(
        int pageIndex,
        int pageSize,
        String modifiedSince,
        String codeFilter
) {
    public static HycPageRequest of(int pageIndex, int pageSize, String modifiedSince) {
        return new HycPageRequest(pageIndex, pageSize, modifiedSince, null);
    }

    public static HycPageRequest of(int pageIndex, int pageSize, String modifiedSince, String codeFilter) {
        return new HycPageRequest(pageIndex, pageSize, modifiedSince,
                codeFilter == null || codeFilter.isBlank() ? null : codeFilter.trim());
    }
}
