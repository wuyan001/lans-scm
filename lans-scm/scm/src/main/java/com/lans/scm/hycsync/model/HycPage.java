package com.lans.scm.hycsync.model;

import java.util.List;

public record HycPage<T>(
        int pageIndex,
        int pageSize,
        long totalCount,
        boolean hasMore,
        List<T> list
) {
    public HycPage {
        list = List.copyOf(list);
    }
}
