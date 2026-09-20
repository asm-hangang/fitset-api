package com.fitset.workouttemplate.domain;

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
@Table(name = "workout_exercise_template")
@AttributeOverride(name = "id", column = @Column(name = "workout_exercise_template_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutExerciseTemplate extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_template_id", nullable = false)
    private WorkoutTemplate workoutTemplate;

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @OneToMany(mappedBy = "workoutExerciseTemplate", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    @BatchSize(size = 100)
    private final List<WorkoutExerciseSetTemplate> sets = new ArrayList<>();

    WorkoutExerciseTemplate(WorkoutTemplate workoutTemplate, UUID exerciseId, int sortOrder) {
        this.workoutTemplate = workoutTemplate;
        this.exerciseId = exerciseId;
        this.sortOrder = sortOrder;
    }

    public WorkoutExerciseSetTemplate addSet(BigDecimal defaultWeight, int targetReps, int targetDuration) {
        WorkoutExerciseSetTemplate set = new WorkoutExerciseSetTemplate(
                this, sets.size(), defaultWeight, targetReps, targetDuration);
        sets.add(set);

        return set;
    }
}
