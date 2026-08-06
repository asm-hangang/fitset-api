package com.fitset.internal.dto;

import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutSet;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * 내부 API 최근 운동 기록 응답. 앱 응답과 달리 종목을 UUID 가 아닌 slug 로 참조하고,
 * 세트가 어떤 측정값을 담고 있는지 AI 서버가 판단할 수 있도록 종목의 기록 방식(exerciseType)을 함께 준다.
 */
public record InternalWorkoutResponse(
        UUID id,
        UUID routineId,
        Instant startedAt,
        Instant endedAt,
        int activeDurationSeconds,
        List<InnerExerciseResponse> exercises) {

    public static InternalWorkoutResponse from(Workout workout) {
        return new InternalWorkoutResponse(
                workout.getId(),
                workout.getRoutineId(),
                workout.getStartedAt(),
                workout.getEndedAt(),
                workout.getActiveDurationSeconds(),
                workout.getExercises().stream().map(InnerExerciseResponse::from).toList());
    }

    public record InnerExerciseResponse(
            UUID id,
            String slug,
            String exerciseName,
            String exerciseType,
            int orderIndex,
            List<InnerSetResponse> sets) {

        public static InnerExerciseResponse from(WorkoutExercise workoutExercise) {
            return new InnerExerciseResponse(
                    workoutExercise.getId(),
                    workoutExercise.getExercise().getSlug(),
                    workoutExercise.getExercise().getName(),
                    workoutExercise.getExercise().getExerciseType().name(),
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
