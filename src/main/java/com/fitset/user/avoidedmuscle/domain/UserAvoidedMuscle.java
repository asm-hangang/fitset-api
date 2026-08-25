package com.fitset.user.avoidedmuscle.domain;

import static java.util.Objects.requireNonNull;

import com.fitset.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "user_avoided_muscle",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "muscle_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserAvoidedMuscle extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "muscle_id", nullable = false)
    private UUID muscleId;

    private UserAvoidedMuscle(UUID userId, UUID muscleId) {
        this.userId = requireNonNull(userId);
        this.muscleId = requireNonNull(muscleId);
    }

    public static UserAvoidedMuscle create(UUID userId, UUID muscleId) {
        return new UserAvoidedMuscle(userId, muscleId);
    }
}
