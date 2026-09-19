package com.fitset.user.repository;

import com.fitset.user.entity.UserProfileEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface UserProfileRepository extends Repository<UserProfileEntity, UUID> {

    Optional<UserProfileEntity> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);

    UserProfileEntity save(UserProfileEntity userProfile);
}
