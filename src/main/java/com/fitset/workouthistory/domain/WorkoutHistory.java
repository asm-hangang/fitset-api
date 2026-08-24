package com.fitset.workouthistory.domain;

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
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "workout_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutHistory extends BaseEntity {


    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "workout_template_id")
    private UUID workoutTemplateId;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at", nullable = false)
    private Instant endedAt;

    @Column(name = "active_duration_seconds", nullable = false)
    private int activeDurationSeconds;

    @BatchSize(size = 100)
    @OneToMany(mappedBy = "workoutHistory", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<WorkoutHistoryExercise> exercises = new ArrayList<>();

    private WorkoutHistory(UUID userId, UUID workoutTemplateId, Instant startedAt, Instant endedAt, int activeDurationSeconds) {
        this.userId = requireNonNull(userId);
        this.workoutTemplateId = workoutTemplateId;
        this.startedAt = requireNonNull(startedAt);
        this.endedAt = requireNonNull(endedAt);
        this.activeDurationSeconds = activeDurationSeconds;
    }

    public static WorkoutHistory create(
            UUID userId,
            UUID workoutTemplateId,
            Instant startedAt,
            Instant endedAt,
            int activeDurationSeconds
    ) {
        validateSession(startedAt, endedAt);
        return new WorkoutHistory(userId, workoutTemplateId, startedAt, endedAt, activeDurationSeconds);
    }

    public void replaceSnapshot(UUID workoutTemplateId, Instant startedAt, Instant endedAt, int activeDurationSeconds) {
        validateSession(startedAt, endedAt);
        this.workoutTemplateId = workoutTemplateId;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.activeDurationSeconds = activeDurationSeconds;
        this.exercises.clear();
    }

    private static void validateSession(Instant startedAt, Instant endedAt) {
        if (requireNonNull(endedAt).isBefore(requireNonNull(startedAt))) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }

    public WorkoutHistoryExercise addExercise(UUID exerciseId) {
        WorkoutHistoryExercise exercise = new WorkoutHistoryExercise(this, exerciseId, exercises.size());
        exercises.add(exercise);
        return exercise;
    }

    public int exerciseCount() {
        return exercises.size();
    }

    public List<UUID> exerciseIds() {
        return exercises.stream().map(WorkoutHistoryExercise::getExerciseId).distinct().toList();
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new BusinessException(ErrorCode.WORKOUT_FORBIDDEN);
        }
    }
}
