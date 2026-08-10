package com.fitset.workout.domain;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "workout")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Workout {

    private static final int MAX_EXERCISES = 100;

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "routine_id")
    private UUID routineId;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at", nullable = false)
    private Instant endedAt;

    @Column(name = "active_duration_seconds", nullable = false)
    private int activeDurationSeconds;

    @BatchSize(size = 100)
    @OneToMany(mappedBy = "workout", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<WorkoutExercise> exercises = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    private Workout(UUID userId, UUID routineId, Instant startedAt, Instant endedAt, int activeDurationSeconds) {
        this.userId = userId;
        this.routineId = routineId;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.activeDurationSeconds = activeDurationSeconds;
    }

    public static Workout create(
            UUID userId, UUID routineId, Instant startedAt, Instant endedAt, int activeDurationSeconds) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        validateSession(startedAt, endedAt, activeDurationSeconds);
        return new Workout(userId, routineId, startedAt, endedAt, activeDurationSeconds);
    }

    public static Workout create(
            UUID userId,
            UUID routineId,
            Instant startedAt,
            Instant endedAt,
            int activeDurationSeconds,
            List<WorkoutExercisePlan> plans) {
        Workout workout = create(userId, routineId, startedAt, endedAt, activeDurationSeconds);
        workout.applyPlans(plans);
        return workout;
    }

    public void replaceSnapshot(
            UUID routineId,
            Instant startedAt,
            Instant endedAt,
            int activeDurationSeconds,
            List<WorkoutExercisePlan> plans) {
        validateSession(startedAt, endedAt, activeDurationSeconds);
        this.routineId = routineId;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.activeDurationSeconds = activeDurationSeconds;
        this.exercises.clear();
        applyPlans(plans);
    }

    private static void validateSession(Instant startedAt, Instant endedAt, int activeDurationSeconds) {
        if (startedAt == null || endedAt == null || endedAt.isBefore(startedAt) || activeDurationSeconds < 0) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }

    private void applyPlans(List<WorkoutExercisePlan> plans) {
        if (plans.isEmpty() || plans.size() > MAX_EXERCISES) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        for (int i = 0; i < plans.size(); i++) {
            WorkoutExercisePlan plan = plans.get(i);
            exercises.add(WorkoutExercise.create(this, plan.exerciseId(), i, plan.sets()));
        }
    }

    public List<WorkoutExercise> getExercises() {
        return Collections.unmodifiableList(exercises);
    }

    public int exerciseCount() {
        return exercises.size();
    }

    public List<UUID> exerciseIds() {
        return exercises.stream().map(WorkoutExercise::getExerciseId).distinct().toList();
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new BusinessException(ErrorCode.WORKOUT_FORBIDDEN);
        }
    }
}
