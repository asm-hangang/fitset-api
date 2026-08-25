package com.fitset.workouttemplate.domain;

import com.fitset.common.domain.BaseEntity;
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
@Table(name = "workout_template_set")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutTemplateSet extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_template_exercise_id", nullable = false)
    private WorkoutTemplateExercise workoutTemplateExercise;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @Column(name = "default_weight", nullable = false, precision = 6, scale = 2)
    private BigDecimal defaultWeight;

    @Column(name = "target_reps", nullable = false)
    private int targetReps;

    @Column(name = "target_duration_seconds", nullable = false)
    private int targetDurationSeconds;

    WorkoutTemplateSet(
            WorkoutTemplateExercise workoutTemplateExercise,
            int orderIndex,
            BigDecimal defaultWeight,
            int targetReps,
            int targetDurationSeconds
    ) {
        this.workoutTemplateExercise = workoutTemplateExercise;
        this.orderIndex = orderIndex;
        this.defaultWeight = defaultWeight;
        this.targetReps = targetReps;
        this.targetDurationSeconds = targetDurationSeconds;
    }

}
