package com.fitset.workouttemplate.entity;

import com.fitset.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "workout_exercise_template")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutExerciseTemplateEntity extends BaseEntity {

    @Column(name = "workout_template_id", nullable = false)
    private UUID workoutTemplateId;

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    public WorkoutExerciseTemplateEntity(UUID workoutTemplateId, UUID exerciseId, int sortOrder) {
        this.workoutTemplateId = workoutTemplateId;
        this.exerciseId = exerciseId;
        this.sortOrder = sortOrder;
    }
}
