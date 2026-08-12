package com.fitset.auth.repository;

import com.fitset.auth.domain.RefreshToken;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface RefreshTokenRepository extends Repository<RefreshToken, UUID> {

    Optional<RefreshToken> findByUserId(UUID userId);

    Optional<RefreshToken> findByTokenValue(String tokenValue);

    RefreshToken save(RefreshToken refreshToken);

    void deleteByUserId(UUID userId);
}
