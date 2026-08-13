package com.fitset.workout;

import com.fitset.common.BaseEntity;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.Collections;
import com.fitset.workout.WorkoutCommitRequest.InnerSetRequest;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "workout_exercise")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutExercise extends BaseEntity {

    private static final int MAX_SETS = 100;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_id", nullable = false)
    private Workout workout;

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @BatchSize(size = 100)
    @OneToMany(mappedBy = "workoutExercise", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("orderIndex ASC")
    private List<WorkoutSet> sets = new ArrayList<>();

    private WorkoutExercise(Workout workout, UUID exerciseId, int orderIndex) {
        this.workout = workout;
        this.exerciseId = exerciseId;
        this.orderIndex = orderIndex;
    }

    static WorkoutExercise create(Workout workout, UUID exerciseId, int orderIndex, List<InnerSetRequest> setPlans) {
        if (setPlans.isEmpty() || setPlans.size() > MAX_SETS) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        WorkoutExercise workoutExercise = new WorkoutExercise(workout, exerciseId, orderIndex);
        for (int i = 0; i < setPlans.size(); i++) {
            InnerSetRequest setPlan = setPlans.get(i);
            workoutExercise.sets.add(WorkoutSet.create(
                    workoutExercise, i, setPlan.weight(), setPlan.reps(), setPlan.durationSeconds(),
                    setPlan.restSeconds()));
        }
        return workoutExercise;
    }

    public List<WorkoutSet> getSets() {
        return Collections.unmodifiableList(sets);
    }
}
