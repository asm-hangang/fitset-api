package com.fitset.core.exercise.domain;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toUnmodifiableMap;

import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class Exercises {
    private final Map<UUID, Exercise> byId;

    public Exercises(Collection<Exercise> exercises) {
        byId = exercises.stream().collect(toUnmodifiableMap(Exercise::getId, identity()));
    }

    public void verifyContainsAll(Set<UUID> ids) {
        if (!byId.keySet().containsAll(ids)) {
            throw new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND);
        }
    }

    public ExerciseType typeOf(UUID id) {
        Exercise exercise = byId.get(id);
        if (exercise == null) {
            throw new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND);
        }
        return exercise.getExerciseType();
    }

    public ExerciseMuscles muscles() {
        return ExerciseMuscles.from(byId.values());
    }
}
