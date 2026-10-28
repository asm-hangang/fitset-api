package com.fitset.core.domain.workout;

import com.fitset.core.domain.common.BaseEntity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.ExerciseType;
import jakarta.persistence.CascadeType;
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
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "workout_exercise_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutExercise extends BaseEntity {

    private static final int MAX_SETS = 100;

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

    public WorkoutExerciseSet addSet(
            ExerciseType exerciseType,
            @Nullable BigDecimal weight,
            @Nullable Integer reps,
            @Nullable Integer duration,
            int rest
    ) {
        if (sets.size() >= MAX_SETS) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        WorkoutExerciseSet set = new WorkoutExerciseSet(
                this, workout.getUserId(), exerciseId, sets.size(), exerciseType, weight, reps, duration, rest);
        sets.add(set);
        workout.addVolume(set.volume());

        return set;
    }

    void copySet(WorkoutExerciseSet source) {
        WorkoutExerciseSet set = new WorkoutExerciseSet(this, workout.getUserId(), exerciseId, sets.size(), source);
        sets.add(set);
        workout.addVolume(set.volume());
    }
}
