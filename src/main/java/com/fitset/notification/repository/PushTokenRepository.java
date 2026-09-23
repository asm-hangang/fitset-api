package com.fitset.notification.repository;

import com.fitset.notification.domain.PushToken;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface PushTokenRepository extends Repository<PushToken, UUID> {

    Optional<PushToken> findByToken(String token);

    PushToken save(PushToken pushToken);

    void deleteAllByUserId(UUID userId);
}
