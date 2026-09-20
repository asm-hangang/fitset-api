package com.fitset.workouttemplate.domain;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._common.exception.BusinessException;
import com.fitset._common.exception.ErrorCode;
import com.fitset._common.domain.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "workout_template")
@AttributeOverride(name = "id", column = @Column(name = "workout_template_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutTemplate extends BaseEntity {

    @Column(name = "social_user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String name;

    @Column(name = "is_ai_generated", nullable = false)
    private boolean aiGenerated;

    @OneToMany(mappedBy = "workoutTemplate", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    private final List<WorkoutExerciseTemplate> exercises = new ArrayList<>();

    public WorkoutTemplate(UUID userId, String name, boolean aiGenerated) {
        this.userId = userId;
        this.name = name;
        this.aiGenerated = aiGenerated;
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new BusinessException(ErrorCode.ROUTINE_FORBIDDEN);
        }
    }

    public void replaceWith(WorkoutTemplate source) {
        this.name = source.name;
        this.aiGenerated = source.aiGenerated;
        exercises.clear();
        source.exercises.forEach(this::copy);
    }

    public WorkoutExerciseTemplate addExercise(UUID exerciseId) {
        WorkoutExerciseTemplate exercise = new WorkoutExerciseTemplate(this, exerciseId, exercises.size());
        exercises.add(exercise);

        return exercise;
    }

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(WorkoutExerciseTemplate::getExerciseId).collect(toUnmodifiableSet());
    }

    private void copy(WorkoutExerciseTemplate source) {
        WorkoutExerciseTemplate added = addExercise(source.getExerciseId());
        source.getSets().forEach(set ->
                added.addSet(set.getDefaultWeight(), set.getTargetReps(), set.getTargetDuration()));
    }
}
