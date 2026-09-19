package com.fitset.workout.repository;

import com.fitset.workout.entity.PersonalRecordEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface PersonalRecordRepository extends Repository<PersonalRecordEntity, UUID> {

    PersonalRecordEntity save(PersonalRecordEntity personalRecord);

    List<PersonalRecordEntity> findByUserIdAndExerciseIdIn(UUID userId, Collection<UUID> exerciseIds);

    void deleteByUserIdAndExerciseIdIn(UUID userId, Collection<UUID> exerciseIds);
}
