package com.fitset.workouthistory.domain;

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
import java.time.Duration;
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

    @Column(name = "pause_seconds", nullable = false)
    private int pauseSeconds;

    @BatchSize(size = 100)
    @OneToMany(mappedBy = "workoutHistory", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<WorkoutHistoryExercise> exercises = new ArrayList<>();

    private WorkoutHistory(UUID userId, UUID workoutTemplateId, Instant startedAt, Instant endedAt, int pauseSeconds) {
        this.userId = requireNonNull(userId);
        this.workoutTemplateId = workoutTemplateId;
        this.startedAt = requireNonNull(startedAt);
        this.endedAt = requireNonNull(endedAt);
        this.pauseSeconds = pauseSeconds;
    }

    public static WorkoutHistory create(
            UUID userId,
            UUID workoutTemplateId,
            Instant startedAt,
            Instant endedAt,
            int pauseSeconds
    ) {
        validateSession(startedAt, endedAt, pauseSeconds);
        return new WorkoutHistory(userId, workoutTemplateId, startedAt, endedAt, pauseSeconds);
    }

    public void replaceSnapshot(UUID workoutTemplateId, Instant startedAt, Instant endedAt, int pauseSeconds) {
        validateSession(startedAt, endedAt, pauseSeconds);
        this.workoutTemplateId = workoutTemplateId;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.pauseSeconds = pauseSeconds;
        this.exercises.clear();
    }

    private static void validateSession(Instant startedAt, Instant endedAt, int pauseSeconds) {
        if (requireNonNull(endedAt).isBefore(requireNonNull(startedAt))) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        if (pauseSeconds > elapsedSeconds(startedAt, endedAt)) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }

    // 순수 운동 시간은 저장하지 않고 유도한다. 함께 저장하면 경과 시간과 어긋난 값이 남을 수 있다.
    public int activeDurationSeconds() {
        return elapsedSeconds(startedAt, endedAt) - pauseSeconds;
    }

    private static int elapsedSeconds(Instant startedAt, Instant endedAt) {
        return (int) Duration.between(startedAt, endedAt).toSeconds();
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
