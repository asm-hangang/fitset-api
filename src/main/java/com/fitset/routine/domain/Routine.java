package com.fitset.routine.domain;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Exercise;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "routine")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Routine {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String name;

    @Column(name = "is_ai_generated", nullable = false)
    private boolean aiGenerated;

    @OneToMany(mappedBy = "routine", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<RoutineExercise> exercises = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    private Routine(UUID userId, String name, boolean aiGenerated) {
        this.userId = userId;
        this.name = name;
        this.aiGenerated = aiGenerated;
    }

    public static Routine create(UUID userId, String name) {
        return create(userId, name, false);
    }

    public static Routine create(UUID userId, String name, boolean aiGenerated) {
        if (userId == null || name == null || name.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        return new Routine(userId, name, aiGenerated);
    }

    public static Routine create(UUID userId, String name, boolean aiGenerated, List<RoutineExercisePlan> plans) {
        Routine routine = create(userId, name, aiGenerated);
        routine.applyPlans(plans);
        return routine;
    }

    /** 이름·AI 여부를 갱신하고 하위 트리를 계획대로 전량 교체한다(기존 종목·세트는 orphanRemoval 로 삭제). */
    public void replaceSnapshot(String name, boolean aiGenerated, List<RoutineExercisePlan> plans) {
        if (name == null || name.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        this.name = name;
        this.aiGenerated = aiGenerated;
        this.exercises.clear();
        applyPlans(plans);
    }

    private void applyPlans(List<RoutineExercisePlan> plans) {
        for (int i = 0; i < plans.size(); i++) {
            RoutineExercisePlan plan = plans.get(i);
            RoutineExercise routineExercise = addExercise(plan.exercise(), i);
            for (int j = 0; j < plan.sets().size(); j++) {
                RoutineSetPlan setPlan = plan.sets().get(j);
                routineExercise.addSet(
                        j, setPlan.defaultWeight(), setPlan.targetReps(), setPlan.targetDurationSeconds());
            }
        }
    }

    public RoutineExercise addExercise(Exercise exercise, int orderIndex) {
        RoutineExercise routineExercise = new RoutineExercise(this, exercise, orderIndex);
        exercises.add(routineExercise);
        return routineExercise;
    }

    public int exerciseCount() {
        return exercises.size();
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new BusinessException(ErrorCode.ROUTINE_FORBIDDEN);
        }
    }
}
