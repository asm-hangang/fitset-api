package com.fitset.user.repository;

import com.fitset.user.entity.UserProfileEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface UserProfileRepository extends Repository<UserProfileEntity, UUID> {

    Optional<UserProfileEntity> findByUserId(UUID userId);

    List<UserProfileEntity> findAllByUserIdIn(Collection<UUID> userIds);

    boolean existsByUserId(UUID userId);

    UserProfileEntity save(UserProfileEntity userProfile);
}
