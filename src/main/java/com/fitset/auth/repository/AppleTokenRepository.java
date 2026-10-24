package com.fitset.auth.repository;

import com.fitset.auth.domain.AppleToken;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface AppleTokenRepository extends Repository<AppleToken, UUID> {

    Optional<AppleToken> findByUserId(UUID userId);

    AppleToken save(AppleToken appleToken);

    void deleteByUserId(UUID userId);
}
