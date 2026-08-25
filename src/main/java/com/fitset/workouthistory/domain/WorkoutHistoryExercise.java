package com.fitset.workouthistory.domain;

import com.fitset.common.domain.BaseEntity;
import java.math.BigDecimal;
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
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "workout_history_exercise")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutHistoryExercise extends BaseEntity {


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_history_id", nullable = false)
    private WorkoutHistory workoutHistory;

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @BatchSize(size = 100)
    @OneToMany(mappedBy = "workoutHistoryExercise", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("orderIndex ASC")
    private List<WorkoutHistorySet> sets = new ArrayList<>();

    WorkoutHistoryExercise(WorkoutHistory workoutHistory, UUID exerciseId, int orderIndex) {
        this.workoutHistory = workoutHistory;
        this.exerciseId = exerciseId;
        this.orderIndex = orderIndex;
    }

    public WorkoutHistorySet addSet(BigDecimal weight, int reps, int durationSeconds, int restSeconds) {
        WorkoutHistorySet set = new WorkoutHistorySet(this, sets.size(), weight, reps, durationSeconds, restSeconds);
        sets.add(set);
        return set;
    }
}
