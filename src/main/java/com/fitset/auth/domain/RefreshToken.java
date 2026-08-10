package com.fitset.auth.domain;

import com.fitset.common.domain.BaseTimeEntity;
import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "refresh_token")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshToken extends BaseTimeEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "token_value", nullable = false)
    private String tokenValue;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    private RefreshToken(UUID userId, String tokenValue, Instant expiresAt) {
        this.userId = userId;
        this.tokenValue = tokenValue;
        this.expiresAt = expiresAt;
    }

    public static RefreshToken issue(UUID userId, String tokenValue, Instant expiresAt) {
        if (userId == null || tokenValue == null || tokenValue.isBlank() || expiresAt == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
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
