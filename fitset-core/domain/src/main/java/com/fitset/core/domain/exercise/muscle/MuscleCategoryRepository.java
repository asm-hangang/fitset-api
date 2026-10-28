package com.fitset.core.domain.exercise.muscle;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface MuscleCategoryRepository extends Repository<MuscleCategory, UUID> {

    List<MuscleCategory> findAll();

    List<MuscleCategory> findAllByIdIn(Collection<UUID> ids);

    @Query("""
            select m from MuscleCategory m
            where m.id in (select em.muscleId from ExerciseMuscle em where em.exerciseId in :exerciseIds)""")
    List<MuscleCategory> findAllByExerciseIdIn(@Param("exerciseIds") Collection<UUID> exerciseIds);

    long countByIdIn(Collection<UUID> ids);

    default void verifyAllExistByIdIn(Collection<UUID> ids) {
        if (countByIdIn(ids) != ids.size()) {
            throw new FitsetClientErrorException(ClientErrorCode.MUSCLE_NOT_FOUND);
        }
    }

    Optional<MuscleCategory> findById(UUID id);

    default MuscleCategory getById(UUID id) {
        return findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.MUSCLE_NOT_FOUND));
    }

    MuscleCategory save(MuscleCategory muscle);
}
