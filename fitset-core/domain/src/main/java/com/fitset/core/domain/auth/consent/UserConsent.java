package com.fitset.core.domain.auth.consent;

import com.fitset.core.domain.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "user_consent")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserConsent extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConsentType type;

    @Column(nullable = false)
    private boolean agreed;

    @Column(nullable = false)
    private String version;

    public UserConsent(UUID userId, ConsentType type, boolean agreed, String version) {
        this.userId = userId;
        this.type = type;
        this.agreed = agreed;
        this.version = version;
    }

    public boolean declinesRequired() {
        return type.isRequired() && !agreed;
    }

    public boolean sameAs(@Nullable UserConsent other) {
        return other != null && agreed == other.agreed && version.equals(other.version);
    }
}
