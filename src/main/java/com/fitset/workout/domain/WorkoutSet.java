package com.fitset.workout.domain;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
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
@Table(name = "workout_set")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutSet {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_exercise_id", nullable = false)
    private WorkoutExercise workoutExercise;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @Column(name = "weight_kg", nullable = false, precision = 6, scale = 2)
    private BigDecimal weight;

    @Column(nullable = false)
    private int reps;

    @Column(name = "duration_seconds", nullable = false)
    private int durationSeconds;

    @Column(name = "rest_seconds", nullable = false)
    private int restSeconds;

    private WorkoutSet(
            WorkoutExercise workoutExercise,
            int orderIndex,
            BigDecimal weight,
            int reps,
            int durationSeconds,
            int restSeconds) {
        this.workoutExercise = workoutExercise;
        this.orderIndex = orderIndex;
        this.weight = weight;
        this.reps = reps;
        this.durationSeconds = durationSeconds;
        this.restSeconds = restSeconds;
    }

    static WorkoutSet create(
            WorkoutExercise workoutExercise,
            int orderIndex,
            BigDecimal weight,
            Integer reps,
            Integer durationSeconds,
            Integer restSeconds) {
        if (weight == null || reps == null || reps < 1) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        return new WorkoutSet(
                workoutExercise,
                orderIndex,
                weight,
                reps,
                durationSeconds == null ? 0 : durationSeconds,
                restSeconds == null ? 0 : restSeconds);
    }
}
