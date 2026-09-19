package com.fitset.auth.repository;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.entity.SocialUserEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface UserRepository extends Repository<SocialUserEntity, UUID> {

    Optional<SocialUserEntity> findByProviderAndProviderUserId(AuthProvider provider, String providerUserId);

    SocialUserEntity save(SocialUserEntity user);
}
