package com.fitset.workout.component;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.PersonalRecord;
import com.fitset.workout.entity.WorkoutExerciseSetEntity;
import com.fitset.workout.repository.WorkoutExerciseSetRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PersonalRecordFinder {

    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;

    public List<PersonalRecord> findAllOwnedBy(UUID userId, Collection<Exercise> exercises) {
        return exercises.stream()
                .map(exercise -> findOwnedBy(userId, exercise))
                .flatMap(Optional::stream)
                .toList();
    }

    public Set<UUID> findRecordSetIdsOwnedBy(UUID userId, Collection<Exercise> exercises) {
        return findAllOwnedBy(userId, exercises).stream()
                .map(PersonalRecord::setId)
                .collect(toUnmodifiableSet());
    }

    private Optional<PersonalRecord> findOwnedBy(UUID userId, Exercise exercise) {
        return findBestSet(userId, exercise).map(set -> toPersonalRecord(exercise, set));
    }

    private Optional<WorkoutExerciseSetEntity> findBestSet(UUID userId, Exercise exercise) {
        return switch (exercise.exerciseType()) {
            case WEIGHT_AND_REPS ->
                    workoutExerciseSetRepository.findHeaviestByUserIdAndExerciseId(userId, exercise.id());
            case REPS_ONLY ->
                    workoutExerciseSetRepository.findMostRepeatedByUserIdAndExerciseId(userId, exercise.id());
            case DURATION ->
                    workoutExerciseSetRepository.findLongestByUserIdAndExerciseId(userId, exercise.id());
        };
    }

    private PersonalRecord toPersonalRecord(Exercise exercise, WorkoutExerciseSetEntity set) {
        return new PersonalRecord(exercise.id(), exercise.exerciseType(), set.getId(),
                set.getWeight(), set.getReps(), set.getDuration(), set.getOneRepMax());
    }
}
