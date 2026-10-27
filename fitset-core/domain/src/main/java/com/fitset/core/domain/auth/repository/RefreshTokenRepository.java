package com.fitset.core.domain.auth.repository;

import com.fitset.core.domain.auth.RefreshToken;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface RefreshTokenRepository extends Repository<RefreshToken, UUID> {

    Optional<RefreshToken> findByUserId(UUID userId);

    Optional<RefreshToken> findByTokenValue(String tokenValue);

    RefreshToken save(RefreshToken refreshToken);

    void deleteByUserId(UUID userId);
}
