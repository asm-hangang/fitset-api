package com.fitset.auth.repository;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface UserRepository extends Repository<SocialUser, UUID> {

    Optional<SocialUser> findById(UUID id);

    Optional<SocialUser> findByProviderAndProviderUserId(AuthProvider provider, String providerUserId);

    SocialUser save(SocialUser user);

    void deleteById(UUID id);
}
