package com.fitset.workout.domain;

import com.fitset.common.domain.BaseTimeEntity;
import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "workout_set")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutSet extends BaseTimeEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_exercise_id", nullable = false)
    private WorkoutExercise workoutExercise;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @Column(name = "weight_kg", nullable = false, precision = 6, scale = 2)
    private BigDecimal weight;

    @Column(nullable = false)
    private int reps;

    @Column(name = "duration_seconds", nullable = false)
    private int durationSeconds;

    @Column(name = "rest_seconds", nullable = false)
    private int restSeconds;

    private WorkoutSet(
            WorkoutExercise workoutExercise,
            int orderIndex,
            BigDecimal weight,
            int reps,
            int durationSeconds,
            int restSeconds) {
        this.workoutExercise = workoutExercise;
        this.orderIndex = orderIndex;
        this.weight = weight;
        this.reps = reps;
        this.durationSeconds = durationSeconds;
        this.restSeconds = restSeconds;
    }

    /** 어느 값이 유효한지는 조회 시점에 종목 타입으로 판단하므로, 여기서는 타입별 필수값을 따지지 않는다. */
    static WorkoutSet create(
            WorkoutExercise workoutExercise,
            int orderIndex,
            BigDecimal weight,
            Integer reps,
            Integer durationSeconds,
            Integer restSeconds) {
        BigDecimal resolvedWeight = weight == null ? BigDecimal.ZERO : weight;
        int resolvedReps = reps == null ? 0 : reps;
        int resolvedDuration = durationSeconds == null ? 0 : durationSeconds;
        int resolvedRest = restSeconds == null ? 0 : restSeconds;
        requireNotNegative(resolvedWeight, resolvedReps, resolvedDuration, resolvedRest);
        return new WorkoutSet(workoutExercise, orderIndex, resolvedWeight, resolvedReps, resolvedDuration,
                resolvedRest);
    }

    private static void requireNotNegative(BigDecimal weight, int reps, int durationSeconds, int restSeconds) {
        if (weight.signum() < 0 || reps < 0 || durationSeconds < 0 || restSeconds < 0) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }
}
