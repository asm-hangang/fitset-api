package com.fitset.workout.domain;

import static java.util.Objects.requireNonNull;

import com.fitset.common.BaseEntity;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.workout.dto.WorkoutCommitRequest.InnerExerciseRequest;
import com.fitset.workout.dto.WorkoutCommitRequest;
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
@Table(name = "workout")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Workout extends BaseEntity {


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

    private Workout(UUID userId, UUID routineId, Instant startedAt, Instant endedAt, int activeDurationSeconds) {
        this.userId = requireNonNull(userId);
        this.routineId = routineId;
        this.startedAt = requireNonNull(startedAt);
        this.endedAt = requireNonNull(endedAt);
        this.activeDurationSeconds = activeDurationSeconds;
    }

    public static Workout create(UUID userId, WorkoutCommitRequest request) {
        validateSession(request.startedAt(), request.endedAt());
        Workout workout = new Workout(userId, request.routineId(), request.startedAt(), request.endedAt(),
                request.activeDurationSeconds());
        workout.applyPlans(request.exercises());
        return workout;
    }

    public void replaceSnapshot(WorkoutCommitRequest request) {
        validateSession(request.startedAt(), request.endedAt());
        this.routineId = request.routineId();
        this.startedAt = request.startedAt();
        this.endedAt = request.endedAt();
        this.activeDurationSeconds = request.activeDurationSeconds();
        this.exercises.clear();
        applyPlans(request.exercises());
    }

    private static void validateSession(Instant startedAt, Instant endedAt) {
        if (requireNonNull(endedAt).isBefore(requireNonNull(startedAt))) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }

    private void applyPlans(List<InnerExerciseRequest> exercisePlans) {
        for (int i = 0; i < exercisePlans.size(); i++) {
            InnerExerciseRequest plan = exercisePlans.get(i);
            exercises.add(WorkoutExercise.create(this, plan.exerciseId(), i, plan.sets()));
        }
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
