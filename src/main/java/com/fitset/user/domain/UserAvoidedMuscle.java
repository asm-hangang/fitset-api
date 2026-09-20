package com.fitset.user.domain;

import com.fitset._common.domain.BaseEntity;
import jakarta.persistence.AttributeOverride;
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
        uniqueConstraints = @UniqueConstraint(columnNames = {"social_user_id", "muscle_id"}))
@AttributeOverride(name = "id", column = @Column(name = "user_avoided_muscle_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserAvoidedMuscle extends BaseEntity {

    @Column(name = "social_user_id", nullable = false)
    private UUID userId;

    @Column(name = "muscle_id", nullable = false)
    private UUID muscleId;

    public UserAvoidedMuscle(UUID userId, UUID muscleId) {
        this.userId = userId;
        this.muscleId = muscleId;
    }
}
