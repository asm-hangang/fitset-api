package com.fitset.core.exercise.domain;

import com.fitset.global.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.Collection;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "exercise_muscle",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_exercise_muscle",
                        columnNames = {"exercise_id", "muscle_id", "role"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExerciseMuscle extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exercise_id", nullable = false)
    @Getter(AccessLevel.NONE)
    private Exercise exercise;

    @Column(name = "muscle_id", nullable = false)
    private UUID muscleId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MuscleRole role;

    ExerciseMuscle(Exercise exercise, UUID muscleId, MuscleRole role) {
        this.exercise = exercise;
        this.muscleId = muscleId;
        this.role = role;
    }

    public UUID getExerciseId() {
        return exercise.getId();
    }

    boolean isAmong(Collection<UUID> primaryMuscleIds, Collection<UUID> secondaryMuscleIds) {
        return switch (role) {
            case PRIMARY -> primaryMuscleIds.contains(muscleId);
            case SECONDARY -> secondaryMuscleIds.contains(muscleId);
        };
    }
}
