package com.fitset.workouttemplate.domain;

import com.fitset._common.domain.BaseEntity;
import jakarta.persistence.AttributeOverride;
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
@AttributeOverride(name = "id", column = @Column(name = "workout_exercise_set_template_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutExerciseSetTemplate extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_exercise_template_id", nullable = false)
    private WorkoutExerciseTemplate workoutExerciseTemplate;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "default_weight", nullable = false, precision = 6, scale = 2)
    private BigDecimal defaultWeight;

    @Column(name = "target_reps", nullable = false)
    private int targetReps;

    @Column(name = "target_duration", nullable = false)
    private int targetDuration;

    WorkoutExerciseSetTemplate(
            WorkoutExerciseTemplate workoutExerciseTemplate,
            int sortOrder,
            BigDecimal defaultWeight,
            int targetReps,
            int targetDuration
    ) {
        this.workoutExerciseTemplate = workoutExerciseTemplate;
        this.sortOrder = sortOrder;
        this.defaultWeight = defaultWeight;
        this.targetReps = targetReps;
        this.targetDuration = targetDuration;
    }
}
