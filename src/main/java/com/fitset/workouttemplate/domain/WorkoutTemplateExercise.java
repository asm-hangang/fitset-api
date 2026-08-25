package com.fitset.workouttemplate.domain;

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

@Entity
@Table(name = "workout_template_exercise")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutTemplateExercise extends BaseEntity {


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_template_id", nullable = false)
    private WorkoutTemplate workoutTemplate;

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @OneToMany(mappedBy = "workoutTemplateExercise", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("orderIndex ASC")
    private List<WorkoutTemplateSet> sets = new ArrayList<>();

    WorkoutTemplateExercise(WorkoutTemplate workoutTemplate, UUID exerciseId, int orderIndex) {
        this.workoutTemplate = workoutTemplate;
        this.exerciseId = exerciseId;
        this.orderIndex = orderIndex;
    }

    public WorkoutTemplateSet addSet(BigDecimal defaultWeight, int targetReps, int targetDurationSeconds) {
        WorkoutTemplateSet set = new WorkoutTemplateSet(this, sets.size(), defaultWeight, targetReps, targetDurationSeconds);
        sets.add(set);
        return set;
    }
}
