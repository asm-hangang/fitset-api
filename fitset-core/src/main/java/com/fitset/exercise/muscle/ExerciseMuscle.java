package com.fitset.exercise.muscle;

import com.fitset.common.BaseEntity;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import com.fitset.exercise.Exercise;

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
    private Exercise exercise;

    @Column(name = "muscle_id", nullable = false)
    private UUID muscleId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MuscleRole role;

    private ExerciseMuscle(Exercise exercise, UUID muscleId, MuscleRole role) {
        this.exercise = exercise;
        this.muscleId = muscleId;
        this.role = role;
    }

    public static ExerciseMuscle create(Exercise exercise, UUID muscleId, MuscleRole role) {
        if (exercise == null || muscleId == null || role == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        return new ExerciseMuscle(exercise, muscleId, role);
    }
}
