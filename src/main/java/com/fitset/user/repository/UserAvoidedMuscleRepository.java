package com.fitset.user.repository;

import com.fitset.common.DataAccess;
import com.fitset.user.domain.UserAvoidedMuscle;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

@DataAccess
public interface UserAvoidedMuscleRepository extends Repository<UserAvoidedMuscle, UUID> {

    List<UserAvoidedMuscle> findAllByUserId(UUID userId);

    List<UserAvoidedMuscle> saveAll(Iterable<UserAvoidedMuscle> avoidedMuscles);

    void deleteAllByUserId(UUID userId);
}
