package com.fitset.workouttemplate.entity;

import com.fitset.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "workout_exercise_set_template")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutExerciseSetTemplateEntity extends BaseEntity {

    @Column(name = "workout_exercise_template_id", nullable = false)
    private UUID workoutExerciseTemplateId;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @Column(name = "default_weight", nullable = false, precision = 6, scale = 2)
    private BigDecimal defaultWeight;

    @Column(name = "target_reps", nullable = false)
    private int targetReps;

    @Column(name = "target_duration", nullable = false)
    private int targetDuration;

    public WorkoutExerciseSetTemplateEntity(
            UUID workoutExerciseTemplateId,
            int orderIndex,
            BigDecimal defaultWeight,
            int targetReps,
            int targetDuration
    ) {
        this.workoutExerciseTemplateId = workoutExerciseTemplateId;
        this.orderIndex = orderIndex;
        this.defaultWeight = defaultWeight;
        this.targetReps = targetReps;
        this.targetDuration = targetDuration;
    }
}
