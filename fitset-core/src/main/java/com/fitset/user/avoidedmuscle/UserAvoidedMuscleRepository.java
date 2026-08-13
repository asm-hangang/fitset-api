package com.fitset.user.avoidedmuscle;

import com.fitset.common.DataAccess;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

@DataAccess
public interface UserAvoidedMuscleRepository extends Repository<UserAvoidedMuscle, UUID> {

    List<UserAvoidedMuscle> findAllByUserId(UUID userId);

    List<UserAvoidedMuscle> saveAll(Iterable<UserAvoidedMuscle> avoidedMuscles);

    void deleteAllByUserId(UUID userId);
}
