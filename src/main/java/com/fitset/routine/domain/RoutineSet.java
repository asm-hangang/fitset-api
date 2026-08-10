package com.fitset.routine.domain;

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
@Table(name = "routine_set")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RoutineSet extends BaseTimeEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "routine_exercise_id", nullable = false)
    private RoutineExercise routineExercise;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @Column(name = "default_weight_kg", nullable = false, precision = 6, scale = 2)
    private BigDecimal defaultWeight;

    @Column(name = "target_reps", nullable = false)
    private int targetReps;

    @Column(name = "target_duration_seconds", nullable = false)
    private int targetDurationSeconds;

    private RoutineSet(
            RoutineExercise routineExercise,
            int orderIndex,
            BigDecimal defaultWeight,
            int targetReps,
            int targetDurationSeconds) {
        this.routineExercise = routineExercise;
        this.orderIndex = orderIndex;
        this.defaultWeight = defaultWeight;
        this.targetReps = targetReps;
        this.targetDurationSeconds = targetDurationSeconds;
    }

    /** 어느 값이 유효한지는 조회 시점에 종목 타입으로 판단하므로, 여기서는 타입별 필수값을 따지지 않는다. */
    static RoutineSet create(
            RoutineExercise routineExercise,
            int orderIndex,
            BigDecimal defaultWeight,
            Integer targetReps,
            Integer targetDurationSeconds) {
        BigDecimal weight = defaultWeight == null ? BigDecimal.ZERO : defaultWeight;
        int reps = targetReps == null ? 0 : targetReps;
        int durationSeconds = targetDurationSeconds == null ? 0 : targetDurationSeconds;
        requireNotNegative(weight, reps, durationSeconds);
        return new RoutineSet(routineExercise, orderIndex, weight, reps, durationSeconds);
    }

    private static void requireNotNegative(BigDecimal weight, int reps, int durationSeconds) {
        if (weight.signum() < 0 || reps < 0 || durationSeconds < 0) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }
}
