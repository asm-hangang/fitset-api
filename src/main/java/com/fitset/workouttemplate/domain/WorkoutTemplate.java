package com.fitset.workouttemplate.domain;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset._common.domain.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "workout_template",
        uniqueConstraints = @UniqueConstraint(name = "uk_workout_template_client", columnNames = {"user_id", "client_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutTemplate extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "client_id", nullable = false)
    private UUID clientId;

    @Column(nullable = false)
    private String name;

    @Column(name = "is_ai_generated", nullable = false)
    private boolean aiGenerated;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @OneToMany(mappedBy = "workoutTemplate", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    private final List<WorkoutExerciseTemplate> exercises = new ArrayList<>();

    public WorkoutTemplate(UUID userId, UUID clientId, String name, boolean aiGenerated) {
        this.userId = userId;
        this.clientId = clientId;
        this.name = name;
        this.aiGenerated = aiGenerated;
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.ROUTINE_FORBIDDEN);
        }
    }

    public void verifyNotDeleted() {
        if (deletedAt != null) {
            throw new FitsetClientErrorException(ClientErrorCode.ROUTINE_DELETED);
        }
    }

    public void delete() {
        this.deletedAt = Instant.now();
    }

    public void replaceWith(WorkoutTemplate source) {
        this.name = source.name;
        this.aiGenerated = source.aiGenerated;
        exercises.clear();
        source.exercises.forEach(this::copy);
        markUpdated();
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
