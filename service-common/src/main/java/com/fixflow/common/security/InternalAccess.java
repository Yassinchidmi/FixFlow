package com.fixflow.common.security;

import com.fixflow.common.api.BusinessException;

public final class InternalAccess {
    private InternalAccess() {}
    public static void require(String supplied) {
        String expected = System.getenv().getOrDefault("FIXFLOW_INTERNAL_KEY", "");
        if (expected.isBlank() || supplied == null || !java.security.MessageDigest.isEqual(expected.getBytes(java.nio.charset.StandardCharsets.UTF_8), supplied.getBytes(java.nio.charset.StandardCharsets.UTF_8)))
            throw new BusinessException(40301, "This operation is reserved for an internal service.");
    }
}
