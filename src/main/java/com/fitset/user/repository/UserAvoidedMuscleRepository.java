package com.fitset.user.repository;

import com.fitset.user.entity.UserAvoidedMuscleEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface UserAvoidedMuscleRepository extends Repository<UserAvoidedMuscleEntity, UUID> {

    List<UserAvoidedMuscleEntity> findAllByUserId(UUID userId);

    List<UserAvoidedMuscleEntity> saveAll(Iterable<UserAvoidedMuscleEntity> avoidedMuscles);

    void deleteAllByUserId(UUID userId);
}
