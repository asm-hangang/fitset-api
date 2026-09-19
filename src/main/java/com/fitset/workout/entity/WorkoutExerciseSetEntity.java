package com.fitset.workout.entity;

import com.fitset.common.domain.BaseEntity;
import com.fitset.workout.domain.OneRepMax;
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

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @Column(name = "weight", precision = 6, scale = 2)
    private BigDecimal weight;

    @Column(name = "reps")
    private Integer reps;

    @Column(name = "duration")
    private Integer duration;

    @Column(name = "rest", nullable = false)
    private int rest;

    @Column(name = "one_rep_max", precision = 10, scale = 2)
    private BigDecimal oneRepMax;

    public WorkoutExerciseSetEntity(
            UUID workoutExerciseId,
            UUID userId,
            UUID exerciseId,
            int orderIndex,
            BigDecimal weight,
            Integer reps,
            Integer duration,
            int rest
    ) {
        this.workoutExerciseId = workoutExerciseId;
        this.userId = userId;
        this.exerciseId = exerciseId;
        this.orderIndex = orderIndex;
        this.weight = weight;
        this.reps = reps;
        this.duration = duration;
        this.rest = rest;
        this.oneRepMax = OneRepMax.of(weight, reps);
    }
}
