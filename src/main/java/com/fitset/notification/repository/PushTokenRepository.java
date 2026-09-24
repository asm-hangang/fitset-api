package com.fitset.notification.repository;

import com.fitset.notification.domain.PushToken;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface PushTokenRepository extends Repository<PushToken, UUID> {

    Optional<PushToken> findByToken(String token);

    List<PushToken> findAllByUserId(UUID userId);

    PushToken save(PushToken pushToken);

    void deleteAllByTokenIn(Collection<String> tokens);

    void deleteAllByUserId(UUID userId);
}
