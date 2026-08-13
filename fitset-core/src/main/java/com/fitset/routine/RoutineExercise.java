package com.fitset.routine;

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
import com.fitset.routine.RoutineCommitRequest.InnerSetRequest;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "routine_exercise")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RoutineExercise extends BaseEntity {

    private static final int MAX_SETS = 100;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "routine_id", nullable = false)
    private Routine routine;

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @OneToMany(mappedBy = "routineExercise", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("orderIndex ASC")
    private List<RoutineSet> sets = new ArrayList<>();

    private RoutineExercise(Routine routine, UUID exerciseId, int orderIndex) {
        this.routine = routine;
        this.exerciseId = exerciseId;
        this.orderIndex = orderIndex;
    }

    static RoutineExercise create(Routine routine, UUID exerciseId, int orderIndex, List<InnerSetRequest> setPlans) {
        if (setPlans.isEmpty() || setPlans.size() > MAX_SETS) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        RoutineExercise routineExercise = new RoutineExercise(routine, exerciseId, orderIndex);
        for (int i = 0; i < setPlans.size(); i++) {
            InnerSetRequest setPlan = setPlans.get(i);
            routineExercise.sets.add(RoutineSet.create(
                    routineExercise, i, setPlan.defaultWeight(), setPlan.targetReps(), setPlan.targetDurationSeconds()));
        }
        return routineExercise;
    }

    public List<RoutineSet> getSets() {
        return Collections.unmodifiableList(sets);
    }

}
