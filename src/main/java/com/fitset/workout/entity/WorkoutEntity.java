package com.fitset.workout.entity;

import com.fitset.common.domain.BaseEntity;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercise;
import java.util.List;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "workout_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutEntity extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "workout_template_id")
    private UUID workoutTemplateId;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at", nullable = false)
    private Instant endedAt;

    @Column(name = "active_duration", nullable = false)
    private int activeDuration;

    WorkoutEntity(UUID userId, UUID workoutTemplateId, Instant startedAt, Instant endedAt, int activeDuration) {
        this.userId = userId;
        this.workoutTemplateId = workoutTemplateId;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.activeDuration = activeDuration;
    }

    public static WorkoutEntity of(Workout workout) {
        return new WorkoutEntity(workout.userId(), workout.workoutTemplateId(),
                workout.startedAt(), workout.endedAt(), workout.activeDuration());
    }

    public Workout toWorkout(List<WorkoutExercise> exercises) {
        return new Workout(getId(), userId, workoutTemplateId, startedAt, endedAt, activeDuration, exercises);
    }

    public void apply(Workout workout) {
        this.workoutTemplateId = workout.workoutTemplateId();
        this.startedAt = workout.startedAt();
        this.endedAt = workout.endedAt();
        this.activeDuration = workout.activeDuration();
    }
}
