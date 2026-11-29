package com.fitset.core.training.domain;

import com.fitset.core.exercise.domain.ExerciseType;
import com.fitset.global.common.BaseEntity;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "workout_exercise_set_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutExerciseSet extends BaseEntity {

    private static final int EPLEY_REP_BASE = 30;
    private static final int ONE_REP_MAX_SCALE = 2;
    private static final BigDecimal MAX_WEIGHT = BigDecimal.valueOf(1000);
    private static final int MAX_REPS = 1000;
    private static final int MAX_SECONDS = 86_400;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_exercise_history_id", nullable = false)
    private WorkoutExercise workoutExercise;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "weight", precision = 6, scale = 2)
    private @Nullable BigDecimal weight;

    @Column(name = "reps")
    private @Nullable Integer reps;

    @Column(name = "duration")
    private @Nullable Integer duration;

    @Column(name = "rest", nullable = false)
    private int rest;

    @Column(name = "record_value", precision = 10, scale = 2)
    private @Nullable BigDecimal recordValue;

    WorkoutExerciseSet(
            WorkoutExercise workoutExercise,
            UUID userId,
            UUID exerciseId,
            int sortOrder,
            ExerciseType exerciseType,
            @Nullable BigDecimal weight,
            @Nullable Integer reps,
            @Nullable Integer duration,
            int rest) {
        verifyRange(weight, reps, duration, rest);
        this.workoutExercise = workoutExercise;
        this.userId = userId;
        this.exerciseId = exerciseId;
        this.sortOrder = sortOrder;
        this.weight = weight;
        this.reps = reps;
        this.duration = duration;
        this.rest = rest;
        this.recordValue = recordValueOf(exerciseType);
    }

    WorkoutExerciseSet(
            WorkoutExercise workoutExercise, UUID userId, UUID exerciseId, int sortOrder, WorkoutExerciseSet source) {
        this.workoutExercise = workoutExercise;
        this.userId = userId;
        this.exerciseId = exerciseId;
        this.sortOrder = sortOrder;
        this.weight = source.weight;
        this.reps = source.reps;
        this.duration = source.duration;
        this.rest = source.rest;
        this.recordValue = source.recordValue;
    }

    private static void verifyRange(
            @Nullable BigDecimal weight, @Nullable Integer reps, @Nullable Integer duration, int rest) {
        if ((weight != null && (weight.signum() < 0 || weight.compareTo(MAX_WEIGHT) > 0))
                || (reps != null && (reps < 0 || reps > MAX_REPS))
                || (duration != null && (duration < 0 || duration > MAX_SECONDS))
                || rest < 0
                || rest > MAX_SECONDS) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    public BigDecimal volume() {
        if (weight == null || reps == null) {
            return BigDecimal.ZERO;
        }

        return weight.multiply(BigDecimal.valueOf(reps));
    }

    public @Nullable BigDecimal oneRepMax() {
        if (weight == null || reps == null) {
            return null;
        }
        if (reps <= 1) {
            return weight.setScale(ONE_REP_MAX_SCALE, RoundingMode.HALF_UP);
        }

        return weight.multiply(BigDecimal.valueOf(EPLEY_REP_BASE + reps))
                .divide(BigDecimal.valueOf(EPLEY_REP_BASE), ONE_REP_MAX_SCALE, RoundingMode.HALF_UP);
    }

    private @Nullable BigDecimal recordValueOf(ExerciseType exerciseType) {
        BigDecimal measured =
                switch (exerciseType) {
                    case WEIGHT_AND_REPS -> oneRepMax();
                    case REPS_ONLY -> reps == null ? null : BigDecimal.valueOf(reps);
                    case DURATION -> duration == null ? null : BigDecimal.valueOf(duration);
                };
        if (measured == null || measured.signum() <= 0) {
            return null;
        }

        return measured;
    }
}
