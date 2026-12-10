package com.fitset.core.exercise.repository;

import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MuscleCategoryRepository extends JpaRepository<MuscleCategory, UUID> {

    List<MuscleCategory> findAllByIdIn(Collection<UUID> ids);

    @Query(
            """
            select m from MuscleCategory m
            where m.id in (select em.muscleId from ExerciseMuscle em where em.exercise.id in :exerciseIds)""")
    List<MuscleCategory> findAllByExerciseIdIn(@Param("exerciseIds") Collection<UUID> exerciseIds);

    long countByIdIn(Collection<UUID> ids);

    default void verifyAllExistByIdIn(Collection<UUID> ids) {
        if (countByIdIn(ids) != ids.size()) {
            throw new FitsetClientErrorException(ClientErrorCode.MUSCLE_NOT_FOUND);
        }
    }

    default MuscleCategory getById(UUID id) {
        return findById(id).orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.MUSCLE_NOT_FOUND));
    }
}
