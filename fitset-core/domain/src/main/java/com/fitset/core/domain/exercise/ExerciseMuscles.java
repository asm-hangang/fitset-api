package com.fitset.core.domain.exercise;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.data.util.Streamable;

public record ExerciseMuscles(List<ExerciseMuscle> values) implements Streamable<ExerciseMuscle> {

    public ExerciseMuscles {
        values = List.copyOf(values);
    }

    public static ExerciseMuscles valueOf(Streamable<ExerciseMuscle> exerciseMuscles) {
        return new ExerciseMuscles(exerciseMuscles.toList());
    }

    public static ExerciseMuscles of(UUID exerciseId, Collection<UUID> primaryIds, Collection<UUID> secondaryIds) {
        verifyRoles(primaryIds, secondaryIds);
        List<ExerciseMuscle> exerciseMuscles = Stream.concat(
                        primaryIds.stream().map(id -> new ExerciseMuscle(exerciseId, id, MuscleRole.PRIMARY)),
                        secondaryIds.stream().map(id -> new ExerciseMuscle(exerciseId, id, MuscleRole.SECONDARY)))
                .toList();

        return new ExerciseMuscles(exerciseMuscles);
    }

    private static void verifyRoles(Collection<UUID> primaryIds, Collection<UUID> secondaryIds) {
        if (primaryIds.stream().anyMatch(secondaryIds::contains)) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Override
    public Iterator<ExerciseMuscle> iterator() {
        return values.iterator();
    }

    public Set<UUID> muscleIds() {
        return values.stream().map(ExerciseMuscle::getMuscleId).collect(toUnmodifiableSet());
    }

    public List<ExerciseMuscle> ofExercise(UUID exerciseId) {
        return values.stream()
                .filter(exerciseMuscle -> exerciseMuscle.getExerciseId().equals(exerciseId))
                .toList();
    }

    public List<UUID> muscleIdsOf(UUID exerciseId, MuscleRole role) {
        return ofExercise(exerciseId).stream()
                .filter(exerciseMuscle -> exerciseMuscle.getRole() == role)
                .map(ExerciseMuscle::getMuscleId)
                .toList();
    }
}
