package com.fitset.routine.domain;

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
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "routine_exercise")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RoutineExercise {

    private static final int MAX_SETS = 100;

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "routine_id", nullable = false)
    private Routine routine;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exercise_id", nullable = false)
    private Exercise exercise;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @OneToMany(mappedBy = "routineExercise", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("orderIndex ASC")
    private List<RoutineSet> sets = new ArrayList<>();

    private RoutineExercise(Routine routine, Exercise exercise, int orderIndex) {
        this.routine = routine;
        this.exercise = exercise;
        this.orderIndex = orderIndex;
    }

    static RoutineExercise create(Routine routine, Exercise exercise, int orderIndex, List<RoutineSetPlan> setPlans) {
        if (setPlans.isEmpty() || setPlans.size() > MAX_SETS) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        RoutineExercise routineExercise = new RoutineExercise(routine, exercise, orderIndex);
        for (int i = 0; i < setPlans.size(); i++) {
            RoutineSetPlan setPlan = setPlans.get(i);
            routineExercise.requireFieldsForType(
                    setPlan.defaultWeight(), setPlan.targetReps(), setPlan.targetDurationSeconds());
            routineExercise.sets.add(RoutineSet.create(
                    routineExercise, i, setPlan.defaultWeight(), setPlan.targetReps(), setPlan.targetDurationSeconds()));
        }
        return routineExercise;
    }

    public List<RoutineSet> getSets() {
        return Collections.unmodifiableList(sets);
    }

    private void requireFieldsForType(BigDecimal defaultWeight, Integer targetReps, Integer targetDurationSeconds) {
        boolean valid = switch (exercise.getExerciseType()) {
            case WEIGHT_AND_REPS -> defaultWeight != null && targetReps != null;
            case REPS_ONLY -> targetReps != null;
            case DURATION -> targetDurationSeconds != null;
        };
        if (!valid) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }
}
