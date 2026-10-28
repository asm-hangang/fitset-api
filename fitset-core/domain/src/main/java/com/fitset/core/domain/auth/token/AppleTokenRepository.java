package com.fitset.core.domain.auth.token;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppleTokenRepository extends JpaRepository<AppleToken, UUID> {

    Optional<AppleToken> findByUserId(UUID userId);

    void deleteByUserId(UUID userId);
}
