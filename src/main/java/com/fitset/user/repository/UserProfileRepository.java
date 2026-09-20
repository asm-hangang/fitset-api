package com.fitset.user.repository;

import com.fitset.user.domain.UserProfile;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface UserProfileRepository extends Repository<UserProfile, UUID> {

    Optional<UserProfile> findByUserId(UUID userId);

    List<UserProfile> findAllByUserIdIn(Collection<UUID> userIds);

    boolean existsByUserId(UUID userId);

    UserProfile save(UserProfile userProfile);
}
