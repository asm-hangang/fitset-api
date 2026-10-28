package com.fitset.core.domain.routine;

import com.fitset.core.domain.common.BaseEntity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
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
@Table(name = "workout_exercise_set_template")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RoutineSet extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_exercise_template_id", nullable = false)
    private RoutineExercise routineExercise;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "default_weight", nullable = false, precision = 6, scale = 2)
    private BigDecimal defaultWeight;

    @Column(name = "target_reps", nullable = false)
    private int targetReps;

    @Column(name = "target_duration", nullable = false)
    private int targetDuration;

    RoutineSet(
            RoutineExercise routineExercise,
            int sortOrder,
            BigDecimal defaultWeight,
            int targetReps,
            int targetDuration
    ) {
        verifyNotNegative(defaultWeight, targetReps, targetDuration);
        this.routineExercise = routineExercise;
        this.sortOrder = sortOrder;
        this.defaultWeight = defaultWeight;
        this.targetReps = targetReps;
        this.targetDuration = targetDuration;
    }

    private static void verifyNotNegative(BigDecimal defaultWeight, int targetReps, int targetDuration) {
        if (defaultWeight.signum() < 0 || targetReps < 0 || targetDuration < 0) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
