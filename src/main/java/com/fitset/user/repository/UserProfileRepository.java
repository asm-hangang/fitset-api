package com.fitset.user.repository;

import com.fitset.common.DataAccess;
import com.fitset.user.domain.UserProfile;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

@DataAccess
public interface UserProfileRepository extends Repository<UserProfile, UUID> {

    Optional<UserProfile> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);

    UserProfile save(UserProfile userProfile);
}
