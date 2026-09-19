package com.fitset.workout.entity;

import com.fitset.common.domain.BaseEntity;
import com.fitset.exercise.domain.ExerciseType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "workout_personal_record")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PersonalRecordEntity extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(name = "workout_exercise_set_history_id", nullable = false)
    private UUID setId;

    @Column(name = "estimated_one_rep_max", precision = 6, scale = 2)
    private BigDecimal estimatedOneRepMax;

    @Column(name = "reps")
    private Integer reps;

    @Column(name = "duration")
    private Integer duration;

    @Column(name = "one_rep_max", precision = 6, scale = 2)
    private BigDecimal oneRepMax;

    public PersonalRecordEntity(
            UUID userId,
            UUID exerciseId,
            ExerciseType exerciseType,
            UUID setId,
            BigDecimal score
    ) {
        this.userId = userId;
        this.exerciseId = exerciseId;
        replaceBest(exerciseType, setId, score);
    }

    public boolean isBeatenBy(ExerciseType exerciseType, BigDecimal score) {
        return score.compareTo(score(exerciseType)) > 0;
    }

    public void replaceBest(ExerciseType exerciseType, UUID setId, BigDecimal score) {
        this.setId = setId;
        this.estimatedOneRepMax = exerciseType == ExerciseType.WEIGHT_AND_REPS ? score : null;
        this.reps = exerciseType == ExerciseType.REPS_ONLY ? score.intValue() : null;
        this.duration = exerciseType == ExerciseType.DURATION ? score.intValue() : null;
    }

    public void raiseOneRepMax(BigDecimal candidate) {
        if (candidate == null || (oneRepMax != null && candidate.compareTo(oneRepMax) <= 0)) {
            return;
        }
        this.oneRepMax = candidate;
    }

    private BigDecimal score(ExerciseType exerciseType) {
        return switch (exerciseType) {
            case WEIGHT_AND_REPS -> estimatedOneRepMax;
            case REPS_ONLY -> BigDecimal.valueOf(reps);
            case DURATION -> BigDecimal.valueOf(duration);
        };
    }
}
