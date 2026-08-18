package com.fitset.user.repository;

import com.fitset.user.domain.AuthProvider;
import com.fitset.user.domain.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface UserRepository extends Repository<User, UUID> {

    Optional<User> findById(UUID id);

    boolean existsById(UUID id);

    Optional<User> findByProviderAndProviderUserId(AuthProvider provider, String providerUserId);

    User save(User user);
}
