package com.fitset.workout.entity;

import com.fitset.common.domain.BaseEntity;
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

    @Column(name = "score", nullable = false, precision = 10, scale = 2)
    private BigDecimal score;

    @Column(name = "one_rep_max", precision = 6, scale = 2)
    private BigDecimal oneRepMax;

    public PersonalRecordEntity(UUID userId, UUID exerciseId, UUID setId, BigDecimal score, BigDecimal oneRepMax) {
        this.userId = userId;
        this.exerciseId = exerciseId;
        this.setId = setId;
        this.score = score;
        this.oneRepMax = oneRepMax;
    }

    public void replaceBest(UUID setId, BigDecimal score, BigDecimal oneRepMax) {
        this.setId = setId;
        this.score = score;
        this.oneRepMax = oneRepMax;
    }
}
