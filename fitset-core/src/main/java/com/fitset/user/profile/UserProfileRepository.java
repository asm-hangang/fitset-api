package com.fitset.user.profile;

import com.fitset.common.DataAccess;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

@DataAccess
public interface UserProfileRepository extends Repository<UserProfile, UUID> {

    Optional<UserProfile> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);

    UserProfile save(UserProfile userProfile);
}
