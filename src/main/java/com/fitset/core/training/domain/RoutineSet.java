package com.fitset.core.training.domain;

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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "routine_set")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RoutineSet extends BaseEntity {

    private static final BigDecimal MAX_WEIGHT = BigDecimal.valueOf(1000);
    private static final int MAX_REPS = 1000;
    private static final int MAX_SECONDS = 86_400;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "routine_exercise_id", nullable = false)
    @Getter(AccessLevel.NONE)
    private RoutineExercise routineExercise;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "default_weight", nullable = false, precision = 6, scale = 2)
    private BigDecimal defaultWeight;

    @Column(name = "target_reps", nullable = false)
    private int targetReps;

    @Column(name = "target_duration_seconds", nullable = false)
    private int targetDuration;

    RoutineSet(
            RoutineExercise routineExercise,
            int sortOrder,
            BigDecimal defaultWeight,
            int targetReps,
            int targetDuration) {
        verifyRange(defaultWeight, targetReps, targetDuration);
        this.routineExercise = routineExercise;
        this.sortOrder = sortOrder;
        this.defaultWeight = defaultWeight;
        this.targetReps = targetReps;
        this.targetDuration = targetDuration;
    }

    private static void verifyRange(BigDecimal defaultWeight, int targetReps, int targetDuration) {
        if (defaultWeight.signum() < 0
                || defaultWeight.compareTo(MAX_WEIGHT) > 0
                || targetReps < 0
                || targetReps > MAX_REPS
                || targetDuration < 0
                || targetDuration > MAX_SECONDS) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
