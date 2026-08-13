package com.fitset.routine;

import static java.util.Objects.requireNonNull;

import com.fitset.common.BaseEntity;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.Collections;
import com.fitset.routine.RoutineCommitRequest.InnerExerciseRequest;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "routine")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Routine extends BaseEntity {


    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String name;

    @Column(name = "is_ai_generated", nullable = false)
    private boolean aiGenerated;

    @OneToMany(mappedBy = "routine", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<RoutineExercise> exercises = new ArrayList<>();

    private Routine(UUID userId, String name, boolean aiGenerated) {
        this.userId = requireNonNull(userId);
        this.name = requireNonNull(name);
        this.aiGenerated = aiGenerated;
    }

    public static Routine create(UUID userId, String name) {
        return create(userId, name, false);
    }

    public static Routine create(UUID userId, String name, boolean aiGenerated) {
        return new Routine(userId, name, aiGenerated);
    }

    public static Routine create(UUID userId, RoutineCommitRequest request) {
        Routine routine = create(userId, request.name(), Boolean.TRUE.equals(request.isAiGenerated()));
        routine.applyPlans(request.exercises());
        return routine;
    }

    public void replaceSnapshot(RoutineCommitRequest request) {
        this.name = requireNonNull(request.name());
        this.aiGenerated = Boolean.TRUE.equals(request.isAiGenerated());
        this.exercises.clear();
        applyPlans(request.exercises());
    }

    private void applyPlans(List<InnerExerciseRequest> exercisePlans) {
        for (int i = 0; i < exercisePlans.size(); i++) {
            InnerExerciseRequest plan = exercisePlans.get(i);
            exercises.add(RoutineExercise.create(this, plan.exerciseId(), i, plan.sets()));
        }
    }

    public List<RoutineExercise> getExercises() {
        return Collections.unmodifiableList(exercises);
    }

    public int exerciseCount() {
        return exercises.size();
    }

    public List<UUID> exerciseIds() {
        return exercises.stream().map(RoutineExercise::getExerciseId).distinct().toList();
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new BusinessException(ErrorCode.ROUTINE_FORBIDDEN);
        }
    }
}
