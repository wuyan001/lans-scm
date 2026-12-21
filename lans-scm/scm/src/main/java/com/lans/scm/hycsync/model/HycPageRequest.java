package com.lans.scm.hycsync.model;

public record HycPageRequest(
        int pageIndex,
        int pageSize,
        String modifiedSince
) {
    public static HycPageRequest of(int pageIndex, int pageSize, String modifiedSince) {
        return new HycPageRequest(pageIndex, pageSize, modifiedSince);
    }
}
