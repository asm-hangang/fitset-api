package com.fitset.workout.dto;

import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.dto.ExerciseSummary;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutSet;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record WorkoutDetailResponse(
        UUID id,
        UUID routineId,
        Instant startedAt,
        Instant endedAt,
        int activeDurationSeconds,
        List<InnerExerciseResponse> exercises) {

    public static WorkoutDetailResponse from(Workout workout, Map<UUID, ExerciseSummary> summaries) {
        return new WorkoutDetailResponse(
                workout.getId(),
                workout.getRoutineId(),
                workout.getStartedAt(),
                workout.getEndedAt(),
                workout.getActiveDurationSeconds(),
                workout.getExercises().stream()
                        .map(exercise -> InnerExerciseResponse.of(exercise, summaries.get(exercise.getExerciseId())))
                        .toList());
    }

    /** @param exerciseType 세트 값이 0 으로 채워지므로, 어느 값이 유효한지 판단할 근거로 함께 내보낸다. */
    public record InnerExerciseResponse(
            UUID id,
            UUID exerciseId,
            String exerciseName,
            ExerciseType exerciseType,
            int orderIndex,
            List<InnerSetResponse> sets) {

        public static InnerExerciseResponse of(WorkoutExercise workoutExercise, ExerciseSummary summary) {
            return new InnerExerciseResponse(
                    workoutExercise.getId(),
                    summary.id(),
                    summary.name(),
                    summary.exerciseType(),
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
