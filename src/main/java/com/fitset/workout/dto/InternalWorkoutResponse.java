package com.fitset.workout.dto;

import com.fitset.exercise.dto.ExerciseSummary;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutSet;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 세트 값이 NOT NULL 이라 미기록과 0 을 구분할 수 없어, 판단 기준으로 종목의 exerciseType 을 함께 내보낸다. */
public record InternalWorkoutResponse(
        UUID id,
        UUID routineId,
        Instant startedAt,
        Instant endedAt,
        int activeDurationSeconds,
        List<InnerExerciseResponse> exercises) {

    public static InternalWorkoutResponse from(Workout workout, Map<UUID, ExerciseSummary> summaries) {
        return new InternalWorkoutResponse(
                workout.getId(),
                workout.getRoutineId(),
                workout.getStartedAt(),
                workout.getEndedAt(),
                workout.getActiveDurationSeconds(),
                workout.getExercises().stream()
                        .map(exercise -> InnerExerciseResponse.of(exercise, summaries.get(exercise.getExerciseId())))
                        .toList());
    }

    public record InnerExerciseResponse(
            UUID id,
            String slug,
            String exerciseName,
            String exerciseType,
            int orderIndex,
            List<InnerSetResponse> sets) {

        public static InnerExerciseResponse of(WorkoutExercise workoutExercise, ExerciseSummary summary) {
            return new InnerExerciseResponse(
                    workoutExercise.getId(),
                    summary.slug(),
                    summary.name(),
                    summary.exerciseType().name(),
                    workoutExercise.getOrderIndex(),
                    workoutExercise.getSets().stream().map(InnerSetResponse::from).toList());
        }
    }

    public record InnerSetResponse(
            UUID id, int orderIndex, BigDecimal weight, int reps, int durationSeconds, int restSeconds) {

        public static InnerSetResponse from(WorkoutSet set) {
            return new InnerSetResponse(
                    set.getId(),
                    set.getOrderIndex(),
                    set.getWeight(),
                    set.getReps(),
                    set.getDurationSeconds(),
                    set.getRestSeconds());
        }
    }
}
