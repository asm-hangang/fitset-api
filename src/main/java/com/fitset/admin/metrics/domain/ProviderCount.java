package com.fitset.admin.metrics.domain;

import com.fitset.core.auth.domain.AuthProvider;

public record ProviderCount(
        AuthProvider provider,
        long userCount
) {
}
