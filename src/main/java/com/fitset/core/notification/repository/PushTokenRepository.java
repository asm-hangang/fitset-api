package com.fitset.core.notification.repository;

import com.fitset.core.notification.domain.PushToken;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PushTokenRepository extends JpaRepository<PushToken, UUID> {

    Optional<PushToken> findByToken(String token);

    List<PushToken> findAllByUserId(UUID userId);

    void deleteAllByTokenIn(Collection<String> tokens);

    void deleteAllByUserId(UUID userId);
}
