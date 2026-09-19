package com.fitset.workout.repository;

import com.fitset.workout.entity.PersonalRecordEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface PersonalRecordRepository extends Repository<PersonalRecordEntity, UUID> {

    PersonalRecordEntity save(PersonalRecordEntity personalRecord);

    List<PersonalRecordEntity> findByUserIdAndExerciseIdIn(UUID userId, Collection<UUID> exerciseIds);

    @Modifying(flushAutomatically = true)
    @Query("""
            delete from PersonalRecordEntity r
            where r.userId = :userId and r.exerciseId in :exerciseIds
            """)
    void deleteByUserIdAndExerciseIdIn(
            @Param("userId") UUID userId,
            @Param("exerciseIds") Collection<UUID> exerciseIds);
}
