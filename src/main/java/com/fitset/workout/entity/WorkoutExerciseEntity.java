package com.fitset.workout.entity;

import com.fitset.common.domain.BaseEntity;
import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutExerciseSet;
import java.util.List;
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

    WorkoutExerciseEntity(UUID workoutId, UUID exerciseId, int orderIndex) {
        this.workoutId = workoutId;
        this.exerciseId = exerciseId;
        this.orderIndex = orderIndex;
    }

    // 순번은 도메인이 들고 있지 않다. 담긴 순서가 곧 순번이다.
    public static WorkoutExerciseEntity of(UUID workoutId, WorkoutExercise exercise, int orderIndex) {
        return new WorkoutExerciseEntity(workoutId, exercise.exerciseId(), orderIndex);
    }

    public WorkoutExercise toWorkoutExercise(Exercise exercise, List<WorkoutExerciseSet> sets) {
        return new WorkoutExercise(getId(), exercise, sets);
    }
}
