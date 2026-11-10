package com.fitset.admin.domain;

import com.fitset.domain.auth.account.AuthProvider;

public record ProviderCount(
        AuthProvider provider,
        long userCount
) {
}
