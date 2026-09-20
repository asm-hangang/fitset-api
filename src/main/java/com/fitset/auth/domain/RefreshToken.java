package com.fitset.auth.domain;

import com.fitset._common.exception.BusinessException;
import com.fitset._common.exception.ErrorCode;
import com.fitset._common.domain.BaseEntity;
import jakarta.persistence.AttributeOverride;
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
@AttributeOverride(name = "id", column = @Column(name = "refresh_token_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshToken extends BaseEntity {

    @Column(name = "social_user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "token_value", nullable = false)
    private String tokenValue;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    public RefreshToken(UUID userId, String tokenValue, Instant expiresAt) {
        this.userId = userId;
        this.tokenValue = tokenValue;
        this.expiresAt = expiresAt;
    }

    // 회전은 값을 통째로 바꾼다. 한 사용자당 한 행만 두므로 새로 넣지 않고 덮어쓴다.
    public void verifyNotExpired(Instant now) {
        if (expiresAt.isBefore(now)) {
            throw new BusinessException(ErrorCode.AUTH_REFRESH_TOKEN_EXPIRED);
        }
    }

    public void apply(String tokenValue, Instant expiresAt) {
        this.tokenValue = tokenValue;
        this.expiresAt = expiresAt;
    }
}
