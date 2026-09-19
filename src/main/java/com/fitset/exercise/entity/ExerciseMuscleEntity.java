package com.fitset.exercise.entity;

import com.fitset.common.domain.BaseEntity;
import com.fitset.exercise.domain.MuscleRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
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
public class ExerciseMuscleEntity extends BaseEntity {

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(name = "muscle_id", nullable = false)
    private UUID muscleId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MuscleRole role;

    public ExerciseMuscleEntity(UUID exerciseId, UUID muscleId, MuscleRole role) {
        this.exerciseId = exerciseId;
        this.muscleId = muscleId;
        this.role = role;
    }
}
