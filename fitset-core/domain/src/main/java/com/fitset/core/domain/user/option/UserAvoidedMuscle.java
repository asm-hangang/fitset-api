package com.fitset.core.domain.user.option;

import com.fitset.core.domain.common.BaseEntity;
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

    public UserAvoidedMuscle(UUID userId, UUID muscleId) {
        this.userId = userId;
        this.muscleId = muscleId;
    }
}
