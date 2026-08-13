package com.fitset.user;

import com.fitset.common.DataAccess;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

@DataAccess
public interface UserRepository extends Repository<User, UUID> {

    Optional<User> findById(UUID id);

    boolean existsById(UUID id);

    Optional<User> findByProviderAndProviderUserId(AuthProvider provider, String providerUserId);

    User save(User user);
}
