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
@Table(name = "workout_exercise_set_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutExerciseSetHistory extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_exercise_history_id", nullable = false)
    private WorkoutExerciseHistory workoutExerciseHistory;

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

    WorkoutExerciseSetHistory(
            WorkoutExerciseHistory workoutExerciseHistory,
            int orderIndex,
            BigDecimal weight,
            int reps,
            int duration,
            int rest
    ) {
        this.workoutExerciseHistory = workoutExerciseHistory;
        this.orderIndex = orderIndex;
        this.weight = weight;
        this.reps = reps;
        this.duration = duration;
        this.rest = rest;
    }

}
