package com.fitset.admin.dto;

import com.fitset.auth.domain.AuthProvider;
import java.time.Instant;
import java.util.UUID;

public record AdminUserSummaryResponse(
        UUID id,
        String nickname,
        String email,
        AuthProvider provider,
        Instant createdAt
) {
}
