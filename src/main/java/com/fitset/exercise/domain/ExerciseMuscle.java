package com.fitset.exercise.domain;

import com.fitset._common.domain.BaseEntity;
import jakarta.persistence.AttributeOverride;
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
@AttributeOverride(name = "id", column = @Column(name = "exercise_muscle_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExerciseMuscle extends BaseEntity {

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(name = "muscle_id", nullable = false)
    private UUID muscleId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MuscleRole role;

    public ExerciseMuscle(UUID exerciseId, UUID muscleId, MuscleRole role) {
        this.exerciseId = exerciseId;
        this.muscleId = muscleId;
        this.role = role;
    }
}
