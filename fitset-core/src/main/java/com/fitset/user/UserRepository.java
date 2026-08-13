package com.fitset.user;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface UserRepository extends Repository<User, UUID> {

    Optional<User> findById(UUID id);

    boolean existsById(UUID id);

    Optional<User> findByProviderAndProviderUserId(String provider, String providerUserId);

    User save(User user);
}
