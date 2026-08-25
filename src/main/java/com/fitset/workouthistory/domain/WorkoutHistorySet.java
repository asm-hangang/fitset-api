package com.fitset.workouthistory.domain;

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
@Table(name = "workout_history_set")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutHistorySet extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_history_exercise_id", nullable = false)
    private WorkoutHistoryExercise workoutHistoryExercise;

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

    WorkoutHistorySet(
            WorkoutHistoryExercise workoutHistoryExercise,
            int orderIndex,
            BigDecimal weight,
            int reps,
            int duration,
            int rest
    ) {
        this.workoutHistoryExercise = workoutHistoryExercise;
        this.orderIndex = orderIndex;
        this.weight = weight;
        this.reps = reps;
        this.duration = duration;
        this.rest = rest;
    }

}
