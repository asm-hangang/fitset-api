package com.fitset.core.domain.user.repository;

import com.fitset.core.domain.user.UserAvoidedMuscle;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface UserAvoidedMuscleRepository extends Repository<UserAvoidedMuscle, UUID> {

    List<UserAvoidedMuscle> findAllByUserId(UUID userId);

    List<UserAvoidedMuscle> saveAll(Iterable<UserAvoidedMuscle> avoidedMuscles);

    @Modifying
    @Query("delete from UserAvoidedMuscle m where m.userId = :userId")
    void deleteAllByUserId(@Param("userId") UUID userId);
}
