package com.fitset.workout.dto;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutExerciseSet;
import com.fitset.workout.domain.Workout;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.stream.IntStream;

public record WorkoutDetailResponse(
        UUID id,
        UUID routineId,
        Instant startedAt,
        Instant endedAt,
        int pause,
        int activeDuration,
        List<InnerExerciseResponse> exercises
) {

    public static WorkoutDetailResponse of(Workout workout) {
        return new WorkoutDetailResponse(
                workout.id(),
                workout.workoutTemplateId(),
                workout.startedAt(),
                workout.endedAt(),
                workout.pause(),
                workout.activeDuration(),
                orderedBy(workout.exercises(), InnerExerciseResponse::of));
    }

    // 순번은 도메인이 들고 있지 않다. 담긴 순서가 곧 순번이다.
    private static <T, R> List<R> orderedBy(List<T> items, BiFunction<T, Integer, R> mapper) {
        return IntStream.range(0, items.size())
                .mapToObj(orderIndex -> mapper.apply(items.get(orderIndex), orderIndex))
                .toList();
    }

    public record InnerExerciseResponse(
            UUID id,
            UUID exerciseId,
            String exerciseName,
            ExerciseType exerciseType,
            int orderIndex,
            List<InnerSetResponse> sets
    ) {

        public static InnerExerciseResponse of(WorkoutExercise workoutExercise, int orderIndex) {
            return new InnerExerciseResponse(
                    workoutExercise.id(),
                    workoutExercise.exercise().getId(),
                    workoutExercise.exercise().getName(),
                    workoutExercise.exercise().getExerciseType(),
                    orderIndex,
                    orderedBy(workoutExercise.sets(), InnerSetResponse::of));
        }
    }

    public record InnerSetResponse(
            UUID id,
            int orderIndex,
            BigDecimal weight,
            int reps,
            int duration,
            int rest
    ) {

        public static InnerSetResponse of(WorkoutExerciseSet set, int orderIndex) {
            return new InnerSetResponse(set.id(), orderIndex, set.weight(), set.reps(), set.duration(), set.rest());
        }
    }
}
