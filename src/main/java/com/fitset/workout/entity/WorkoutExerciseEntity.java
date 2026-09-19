package com.fitset.workout.entity;

import com.fitset.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "workout_exercise_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutExerciseEntity extends BaseEntity {

    @Column(name = "workout_history_id", nullable = false)
    private UUID workoutId;

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    public WorkoutExerciseEntity(UUID workoutId, UUID exerciseId, int orderIndex) {
        this.workoutId = workoutId;
        this.exerciseId = exerciseId;
        this.orderIndex = orderIndex;
    }
}
