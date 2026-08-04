package com.fitset.routine.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "routine_set")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RoutineSet {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "routine_exercise_id", nullable = false)
    private RoutineExercise routineExercise;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @Column(name = "default_weight_kg", precision = 6, scale = 2)
    private BigDecimal defaultWeight;

    @Column(name = "target_reps")
    private Integer targetReps;

    @Column(name = "target_duration_seconds")
    private Integer targetDurationSeconds;

    private RoutineSet(
            RoutineExercise routineExercise,
            int orderIndex,
            BigDecimal defaultWeight,
            Integer targetReps,
            Integer targetDurationSeconds) {
        this.routineExercise = routineExercise;
        this.orderIndex = orderIndex;
        this.defaultWeight = defaultWeight;
        this.targetReps = targetReps;
        this.targetDurationSeconds = targetDurationSeconds;
    }

    static RoutineSet create(
            RoutineExercise routineExercise,
            int orderIndex,
            BigDecimal defaultWeight,
            Integer targetReps,
            Integer targetDurationSeconds) {
        return new RoutineSet(routineExercise, orderIndex, defaultWeight, targetReps, targetDurationSeconds);
    }
}
