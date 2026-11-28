package com.fitset.admin.auth.domain;

import com.fitset.global.common.BaseEntity;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.security.crypto.password.PasswordEncoder;

@Entity
@Table(name = "admin_account")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminAccount extends BaseEntity {

    private static final int MAX_FAILED_LOGIN_COUNT = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(30);

    @Column(name = "login_id", nullable = false, unique = true, length = 50)
    private String loginId;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(name = "failed_login_count", nullable = false)
    private int failedLoginCount;

    @Column(name = "locked_until")
    private @Nullable Instant lockedUntil;

    @Column(name = "last_login_at")
    private @Nullable Instant lastLoginAt;

    public AdminAccount(String loginId, String passwordHash, String name) {
        this.loginId = loginId;
        this.passwordHash = passwordHash;
        this.name = name;
    }

    public void login(String rawPassword, PasswordEncoder passwordEncoder, Instant now) {
        if (lockedUntil != null && now.isBefore(lockedUntil)) {
            throw new FitsetClientErrorException(ClientErrorCode.ADMIN_LOGIN_LOCKED);
        }
        if (!passwordEncoder.matches(rawPassword, passwordHash)) {
            failLogin(now);
            throw new FitsetClientErrorException(ClientErrorCode.ADMIN_LOGIN_FAILED);
        }
        this.failedLoginCount = 0;
        this.lockedUntil = null;
        this.lastLoginAt = now;
    }

    private void failLogin(Instant now) {
        this.failedLoginCount = lockedUntil == null ? failedLoginCount + 1 : 1;
        this.lockedUntil = failedLoginCount >= MAX_FAILED_LOGIN_COUNT ? now.plus(LOCK_DURATION) : null;
    }
}
