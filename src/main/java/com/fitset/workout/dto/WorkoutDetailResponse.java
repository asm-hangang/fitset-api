package com.fitset.workout.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutExerciseSet;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record WorkoutDetailResponse(
        UUID id,
        UUID routineId,
        Instant startedAt,
        Instant endedAt,
        int pause,
        int activeDuration,
        Integer calories,
        List<InnerExerciseResponse> exercises
) {

    public static WorkoutDetailResponse of(
            Workout workout,
            List<Exercise> exercises,
            List<WorkoutExerciseSet> personalRecords,
            BigDecimal bodyWeight
    ) {
        Map<UUID, Exercise> exerciseById = exercises.stream()
                .collect(toMap(Exercise::getId, identity()));
        Set<UUID> personalRecordSetIds = personalRecords.stream()
                .map(WorkoutExerciseSet::getId)
                .collect(toUnmodifiableSet());

        return new WorkoutDetailResponse(
                workout.getId(),
                workout.getWorkoutTemplateId(),
                workout.getStartedAt(),
                workout.getEndedAt(),
                WorkoutSummaryResponse.pauseOf(
                        workout.getStartedAt(), workout.getEndedAt(), workout.getActiveDuration()),
                workout.getActiveDuration(),
                bodyWeight == null ? null : workout.calories(bodyWeight),
                workout.getExercises().stream()
                        .map(exercise -> InnerExerciseResponse.of(
                                exercise, exerciseById.get(exercise.getExerciseId()), personalRecordSetIds))
                        .toList());
    }

    public record InnerExerciseResponse(
            UUID id,
            UUID exerciseId,
            String exerciseName,
            ExerciseType exerciseType,
            int sortOrder,
            List<InnerSetResponse> sets
    ) {

        static InnerExerciseResponse of(
                WorkoutExercise workoutExercise,
                Exercise exercise,
                Set<UUID> personalRecordSetIds
        ) {
            return new InnerExerciseResponse(
                    workoutExercise.getId(),
                    exercise.getId(),
                    exercise.getName(),
                    exercise.getExerciseType(),
                    workoutExercise.getSortOrder(),
                    workoutExercise.getSets().stream()
                            .map(set -> InnerSetResponse.of(set, personalRecordSetIds.contains(set.getId())))
                            .toList());
        }
    }

    public record InnerSetResponse(
            UUID id,
            int sortOrder,
            BigDecimal weight,
            Integer reps,
            Integer duration,
            int rest,
            BigDecimal oneRepMax,
            boolean personalRecord
    ) {

        static InnerSetResponse of(WorkoutExerciseSet set, boolean personalRecord) {
            return new InnerSetResponse(set.getId(), set.getSortOrder(), set.getWeight(),
                    set.getReps(), set.getDuration(), set.getRest(), set.getOneRepMax(), personalRecord);
        }
    }
}
