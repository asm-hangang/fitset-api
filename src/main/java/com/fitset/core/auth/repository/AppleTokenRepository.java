package com.fitset.core.auth.repository;

import com.fitset.core.auth.domain.AppleToken;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppleTokenRepository extends JpaRepository<AppleToken, UUID> {

    Optional<AppleToken> findByUserId(UUID userId);

    void deleteByUserId(UUID userId);
}
