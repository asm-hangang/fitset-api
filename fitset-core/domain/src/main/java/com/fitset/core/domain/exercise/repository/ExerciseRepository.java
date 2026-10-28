package com.fitset.core.domain.exercise.repository;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.Exercise;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface ExerciseRepository extends Repository<Exercise, UUID> {

    List<Exercise> findAll();

    List<Exercise> findAllByIdIn(Collection<UUID> ids);

    long countByIdIn(Collection<UUID> ids);

    default void verifyAllExistByIdIn(Collection<UUID> ids) {
        if (countByIdIn(ids) != ids.size()) {
            throw new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND);
        }
    }

    Optional<Exercise> findById(UUID id);

    default Exercise getById(UUID id) {
        return findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND));
    }

    boolean existsById(UUID id);

    Exercise save(Exercise exercise);
}
