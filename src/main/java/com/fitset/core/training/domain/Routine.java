package com.fitset.core.training.domain;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.global.common.BaseEntity;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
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
import org.hibernate.annotations.BatchSize;
import org.jspecify.annotations.Nullable;

@Entity
@Table(
        name = "workout_template",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_workout_template_client",
                        columnNames = {"user_id", "client_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Routine extends BaseEntity {

    private static final int MAX_EXERCISES = 100;
    private static final int MAX_NAME_LENGTH = 50;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "client_id", nullable = false)
    private UUID clientId;

    @Column(nullable = false)
    private String name;

    @Column(name = "is_ai_generated", nullable = false)
    private boolean aiGenerated;

    @Column(name = "deleted_at")
    private @Nullable Instant deletedAt;

    @OneToMany(mappedBy = "routine", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    @BatchSize(size = 100)
    private final List<RoutineExercise> exercises = new ArrayList<>();

    public Routine(UUID userId, UUID clientId, String name, boolean aiGenerated) {
        verifyName(name);
        this.userId = userId;
        this.clientId = clientId;
        this.name = name;
        this.aiGenerated = aiGenerated;
    }

    private static void verifyName(String name) {
        if (name.length() > MAX_NAME_LENGTH) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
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

    public void replaceWith(Routine source) {
        this.name = source.name;
        this.aiGenerated = source.aiGenerated;
        exercises.clear();
        source.exercises.forEach(this::copy);
        markUpdated();
    }

    public RoutineExercise addExercise(UUID exerciseId) {
        if (exercises.size() >= MAX_EXERCISES) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        RoutineExercise exercise = new RoutineExercise(this, exerciseId, exercises.size());
        exercises.add(exercise);

        return exercise;
    }

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(RoutineExercise::getExerciseId).collect(toUnmodifiableSet());
    }

    public int setCount() {
        return exercises.stream()
                .mapToInt(exercise -> exercise.getSets().size())
                .sum();
    }

    private void copy(RoutineExercise source) {
        RoutineExercise added = addExercise(source.getExerciseId());
        source.getSets()
                .forEach(set -> added.addSet(set.getDefaultWeight(), set.getTargetReps(), set.getTargetDuration()));
    }
}
