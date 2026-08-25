package com.fitset.workouttemplate.domain;

import static java.util.Objects.requireNonNull;

import com.fitset.common.domain.BaseEntity;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "workout_template")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutTemplate extends BaseEntity {


    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String name;

    @Column(name = "is_ai_generated", nullable = false)
    private boolean aiGenerated;

    @OneToMany(mappedBy = "workoutTemplate", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<WorkoutTemplateExercise> exercises = new ArrayList<>();

    private WorkoutTemplate(UUID userId, String name, boolean aiGenerated) {
        this.userId = requireNonNull(userId);
        this.name = requireNonNull(name);
        this.aiGenerated = aiGenerated;
    }

    public static WorkoutTemplate create(UUID userId, String name, boolean aiGenerated) {
        return new WorkoutTemplate(userId, name, aiGenerated);
    }

    public void replaceSnapshot(String name, boolean aiGenerated) {
        this.name = requireNonNull(name);
        this.aiGenerated = aiGenerated;
        this.exercises.clear();
    }

    // 순서는 컬렉션이 정한다. 호출자가 orderIndex 를 넘기지 않으므로 어긋날 수 없다.
    public WorkoutTemplateExercise addExercise(UUID exerciseId) {
        WorkoutTemplateExercise exercise = new WorkoutTemplateExercise(this, exerciseId, exercises.size());
        exercises.add(exercise);
        return exercise;
    }

    public int exerciseCount() {
        return exercises.size();
    }

    public List<UUID> exerciseIds() {
        return exercises.stream().map(WorkoutTemplateExercise::getExerciseId).distinct().toList();
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new BusinessException(ErrorCode.ROUTINE_FORBIDDEN);
        }
    }
}
