package com.fitset.core.domain.auth.token;

import com.fitset.core.domain.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "apple_token")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AppleToken extends BaseEntity {

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "refresh_token", nullable = false, length = 512)
    private String refreshToken;

    public AppleToken(UUID userId, String refreshToken) {
        this.userId = userId;
        this.refreshToken = refreshToken;
    }

    public void apply(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
