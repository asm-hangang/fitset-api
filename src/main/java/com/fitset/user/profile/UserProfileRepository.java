package com.fitset.user.profile;

import com.fitset.user.profile.domain.UserProfile;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface UserProfileRepository extends Repository<UserProfile, UUID> {

    Optional<UserProfile> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);

    UserProfile save(UserProfile userProfile);
}
