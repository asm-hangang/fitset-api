package com.fitset.workout.domain;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Exercise;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "workout_exercise")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutExercise {

    private static final int MAX_SETS = 100;

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_id", nullable = false)
    private Workout workout;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exercise_id", nullable = false)
    private Exercise exercise;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @BatchSize(size = 100)
    @OneToMany(mappedBy = "workoutExercise", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("orderIndex ASC")
    private List<WorkoutSet> sets = new ArrayList<>();

    private WorkoutExercise(Workout workout, Exercise exercise, int orderIndex) {
        this.workout = workout;
        this.exercise = exercise;
        this.orderIndex = orderIndex;
    }

    static WorkoutExercise create(Workout workout, Exercise exercise, int orderIndex, List<WorkoutSetPlan> setPlans) {
        if (setPlans.isEmpty() || setPlans.size() > MAX_SETS) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        WorkoutExercise workoutExercise = new WorkoutExercise(workout, exercise, orderIndex);
        for (int i = 0; i < setPlans.size(); i++) {
            WorkoutSetPlan setPlan = setPlans.get(i);
            workoutExercise.requireMeasureForType(setPlan);
            workoutExercise.sets.add(WorkoutSet.create(
                    workoutExercise, i, setPlan.weight(), setPlan.reps(), setPlan.durationSeconds(),
                    setPlan.restSeconds()));
        }
        return workoutExercise;
    }

    private void requireMeasureForType(WorkoutSetPlan setPlan) {
        boolean valid = switch (exercise.getExerciseType()) {
            case WEIGHT_AND_REPS -> setPlan.weight() != null && setPlan.reps() != null && setPlan.reps() >= 1;
            case REPS_ONLY -> setPlan.reps() != null && setPlan.reps() >= 1;
            case DURATION -> setPlan.durationSeconds() != null && setPlan.durationSeconds() >= 1;
        };
        if (!valid) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }

    public List<WorkoutSet> getSets() {
        return Collections.unmodifiableList(sets);
    }
}
