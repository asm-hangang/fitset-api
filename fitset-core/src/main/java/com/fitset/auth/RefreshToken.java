package com.fitset.auth;

import static java.util.Objects.requireNonNull;

import com.fitset.common.BaseEntity;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "refresh_token")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshToken extends BaseEntity {

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "token_value", nullable = false)
    private String tokenValue;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    private RefreshToken(UUID userId, String tokenValue, Instant expiresAt) {
        this.userId = requireNonNull(userId);
        this.tokenValue = requireNonNull(tokenValue);
        this.expiresAt = requireNonNull(expiresAt);
    }

    public static RefreshToken issue(UUID userId, String tokenValue, Instant expiresAt) {
        return new RefreshToken(userId, tokenValue, expiresAt);
    }

    public void rotate(String newTokenValue, Instant newExpiresAt) {
        if (newTokenValue == null || newTokenValue.isBlank() || newExpiresAt == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        this.tokenValue = newTokenValue;
        this.expiresAt = newExpiresAt;
    }

    public void validateNotExpired(Instant now) {
        if (expiresAt.isBefore(now)) {
            throw new BusinessException(ErrorCode.AUTH_REFRESH_TOKEN_EXPIRED);
        }
    }
}
