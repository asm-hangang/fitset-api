package com.fitset.core.domain.routine;

import com.fitset.core.domain.common.BaseEntity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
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

@Entity
@Table(name = "workout_exercise_template")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RoutineExercise extends BaseEntity {

    private static final int MAX_SETS = 100;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_template_id", nullable = false)
    private Routine routine;

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @OneToMany(mappedBy = "routineExercise", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    @BatchSize(size = 100)
    private final List<RoutineSet> sets = new ArrayList<>();

    RoutineExercise(Routine routine, UUID exerciseId, int sortOrder) {
        this.routine = routine;
        this.exerciseId = exerciseId;
        this.sortOrder = sortOrder;
    }

    public RoutineSet addSet(BigDecimal defaultWeight, int targetReps, int targetDuration) {
        if (sets.size() >= MAX_SETS) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        RoutineSet set = new RoutineSet(
                this, sets.size(), defaultWeight, targetReps, targetDuration);
        sets.add(set);

        return set;
    }
}
