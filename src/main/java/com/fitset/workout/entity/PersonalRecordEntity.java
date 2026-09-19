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

    // 종목 유형마다 비교 기준이 달라, 아래 셋 중 그 종목의 기준 하나만 채운다.
    @Column(name = "estimated_one_rep_max", precision = 6, scale = 2)
    private BigDecimal estimatedOneRepMax;

    @Column(name = "reps")
    private Integer reps;

    @Column(name = "duration")
    private Integer duration;

    // 최고 기록 세트와 다른 세트에서 나올 수 있어 따로 둔다.
    @Column(name = "one_rep_max", precision = 6, scale = 2)
    private BigDecimal oneRepMax;

    public PersonalRecordEntity(UUID userId, UUID exerciseId) {
        this.userId = userId;
        this.exerciseId = exerciseId;
    }

    public BigDecimal score(ExerciseType exerciseType) {
        return switch (exerciseType) {
            case WEIGHT_AND_REPS -> estimatedOneRepMax;
            case REPS_ONLY -> BigDecimal.valueOf(reps);
            case DURATION -> BigDecimal.valueOf(duration);
        };
    }

    public void replaceBest(UUID setId, ExerciseType exerciseType, BigDecimal score) {
        this.setId = setId;
        this.estimatedOneRepMax = exerciseType == ExerciseType.WEIGHT_AND_REPS ? score : null;
        this.reps = exerciseType == ExerciseType.REPS_ONLY ? score.intValue() : null;
        this.duration = exerciseType == ExerciseType.DURATION ? score.intValue() : null;
    }

    public void replaceOneRepMax(BigDecimal oneRepMax) {
        this.oneRepMax = oneRepMax;
    }
}
