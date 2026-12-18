package com.lans.scm.hycsync.model;

public record HycToken(
        String openToken,
        int expiresIn
) {
}
