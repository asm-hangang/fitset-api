package com.fitset.workout.domain;

import com.fitset._common.domain.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "workout_exercise_history")
@AttributeOverride(name = "id", column = @Column(name = "workout_exercise_history_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutExercise extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_history_id", nullable = false)
    private Workout workout;

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @OneToMany(mappedBy = "workoutExercise", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    @BatchSize(size = 100)
    private final List<WorkoutExerciseSet> sets = new ArrayList<>();

    WorkoutExercise(Workout workout, UUID exerciseId, int sortOrder) {
        this.workout = workout;
        this.exerciseId = exerciseId;
        this.sortOrder = sortOrder;
    }

    public WorkoutExerciseSet addSet(BigDecimal weight, Integer reps, Integer duration, int rest) {
        WorkoutExerciseSet set = new WorkoutExerciseSet(
                this, workout.getUserId(), exerciseId, sets.size(), weight, reps, duration, rest);
        sets.add(set);

        return set;
    }
}
