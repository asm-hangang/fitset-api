package com.fitset.workouthistory.dto;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.workouthistory.domain.WorkoutHistory;
import com.fitset.workouthistory.domain.WorkoutHistoryExercise;
import com.fitset.workouthistory.domain.WorkoutHistorySet;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record WorkoutHistoryDetailResponse(
        UUID id,
        UUID routineId,
        Instant startedAt,
        Instant endedAt,
        int pauseSeconds,
        int activeDurationSeconds,
        List<InnerExerciseResponse> exercises
) {

    public static WorkoutHistoryDetailResponse from(WorkoutHistory workoutHistory, Map<UUID, Exercise> exercises) {
        return new WorkoutHistoryDetailResponse(
                workoutHistory.getId(),
                workoutHistory.getWorkoutTemplateId(),
                workoutHistory.getStartedAt(),
                workoutHistory.getEndedAt(),
                workoutHistory.getPauseSeconds(),
                workoutHistory.activeDurationSeconds(),
                workoutHistory.getExercises().stream()
                        .map(exercise -> InnerExerciseResponse.of(exercise, exercises.get(exercise.getExerciseId())))
                        .toList());
    }

    public record InnerExerciseResponse(
            UUID id,
            UUID exerciseId,
            String exerciseName,
            ExerciseType exerciseType,
            int orderIndex,
            List<InnerSetResponse> sets
    ) {

        public static InnerExerciseResponse of(WorkoutHistoryExercise workoutHistoryExercise, Exercise exercise) {
            return new InnerExerciseResponse(
                    workoutHistoryExercise.getId(),
                    exercise.getId(),
                    exercise.getName(),
                    exercise.getExerciseType(),
                    workoutHistoryExercise.getOrderIndex(),
                    workoutHistoryExercise.getSets().stream().map(InnerSetResponse::from).toList());
        }
    }

    public record InnerSetResponse(
            UUID id,
            int orderIndex,
            BigDecimal weight,
            int reps,
            int durationSeconds,
            int restSeconds
    ) {

        public static InnerSetResponse from(WorkoutHistorySet set) {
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
