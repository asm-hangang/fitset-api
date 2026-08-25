package com.fitset.auth.account;

import static java.util.Objects.requireNonNull;

import com.fitset.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "social_user")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SocialUser extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuthProvider provider;

    @Column(name = "provider_user_id", nullable = false)
    private String providerUserId;

    @Column(nullable = false)
    private String email;

    private SocialUser(AuthProvider provider, String providerUserId, String email) {
        this.provider = requireNonNull(provider);
        this.providerUserId = requireNonNull(providerUserId);
        this.email = requireNonNull(email);
    }

    public static SocialUser create(AuthProvider provider, String providerUserId, String email) {
        return new SocialUser(provider, providerUserId, email);
    }
}
