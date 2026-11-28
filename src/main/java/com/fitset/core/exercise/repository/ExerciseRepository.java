package com.fitset.core.exercise.repository;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExerciseRepository extends JpaRepository<Exercise, UUID> {

    List<Exercise> findAllByIdIn(Collection<UUID> ids);

    default List<Exercise> getAllByIdIn(Collection<UUID> ids) {
        List<Exercise> exercises = findAllByIdIn(ids);
        if (exercises.size() != ids.size()) {
            throw new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND);
        }

        return exercises;
    }

    long countByIdIn(Collection<UUID> ids);

    default void verifyAllExistByIdIn(Collection<UUID> ids) {
        if (countByIdIn(ids) != ids.size()) {
            throw new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND);
        }
    }

    default Exercise getById(UUID id) {
        return findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND));
    }
}
