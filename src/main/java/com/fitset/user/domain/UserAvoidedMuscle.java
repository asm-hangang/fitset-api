package com.fitset.user.domain;

import com.fitset.common.domain.BaseTimeEntity;
import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Muscle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(
        name = "user_avoided_muscle",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "muscle_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserAvoidedMuscle extends BaseTimeEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "muscle_id", nullable = false)
    private Muscle muscle;

    private UserAvoidedMuscle(UUID userId, Muscle muscle) {
        this.userId = userId;
        this.muscle = muscle;
    }

    public static UserAvoidedMuscle create(UUID userId, Muscle muscle) {
        if (userId == null || muscle == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        return new UserAvoidedMuscle(userId, muscle);
    }
}
