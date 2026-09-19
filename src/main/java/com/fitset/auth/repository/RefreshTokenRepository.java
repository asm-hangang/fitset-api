package com.fitset.auth.repository;

import com.fitset.auth.entity.RefreshTokenEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface RefreshTokenRepository extends Repository<RefreshTokenEntity, UUID> {

    Optional<RefreshTokenEntity> findByUserId(UUID userId);

    Optional<RefreshTokenEntity> findByTokenValue(String tokenValue);

    RefreshTokenEntity save(RefreshTokenEntity refreshToken);

    void deleteByUserId(UUID userId);
}
