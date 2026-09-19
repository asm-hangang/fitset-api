package com.fitset.workout.entity;

import com.fitset.common.domain.BaseEntity;
import com.fitset.workout.domain.WorkoutExerciseSet;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "workout_exercise_set_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutExerciseSetEntity extends BaseEntity {

    @Column(name = "workout_exercise_history_id", nullable = false)
    private UUID workoutExerciseId;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @Column(name = "weight", nullable = false, precision = 6, scale = 2)
    private BigDecimal weight;

    @Column(nullable = false)
    private int reps;

    @Column(name = "duration", nullable = false)
    private int duration;

    @Column(name = "rest", nullable = false)
    private int rest;

    WorkoutExerciseSetEntity(
            UUID workoutExerciseId,
            int orderIndex,
            BigDecimal weight,
            int reps,
            int duration,
            int rest
    ) {
        this.workoutExerciseId = workoutExerciseId;
        this.orderIndex = orderIndex;
        this.weight = weight;
        this.reps = reps;
        this.duration = duration;
        this.rest = rest;
    }

    public static WorkoutExerciseSetEntity of(UUID workoutExerciseId, WorkoutExerciseSet set, int orderIndex) {
        return new WorkoutExerciseSetEntity(
                workoutExerciseId, orderIndex, set.weight(), set.reps(), set.duration(), set.rest());
    }

    public WorkoutExerciseSet toWorkoutExerciseSet() {
        return new WorkoutExerciseSet(getId(), weight, reps, duration, rest);
    }
}
