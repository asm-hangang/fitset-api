package com.fitset.auth.domain;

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

/**
 * 리프레시 토큰. 사용자당 1개(단일 기기)만 유효하며, 새 로그인·재발급 시 회전(교체)하고 로그아웃 시 삭제한다.
 */
@Entity
@Table(name = "refresh_token")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshToken {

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
        throw new UnsupportedOperationException("TODO(#20): 미구현 - 리프레시 토큰 발급 불변식");
    }

    public void rotate(String newTokenValue, Instant newExpiresAt) {
        throw new UnsupportedOperationException("TODO(#20): 미구현 - 리프레시 토큰 회전");
    }

    public boolean isExpired(Instant now) {
        throw new UnsupportedOperationException("TODO(#20): 미구현 - 만료 판정");
    }
}
