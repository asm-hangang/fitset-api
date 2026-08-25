package com.fitset.auth.account;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface UserRepository extends Repository<SocialUser, UUID> {

    Optional<SocialUser> findById(UUID id);

    boolean existsById(UUID id);

    Optional<SocialUser> findByProviderAndProviderUserId(AuthProvider provider, String providerUserId);

    SocialUser save(SocialUser user);
}
