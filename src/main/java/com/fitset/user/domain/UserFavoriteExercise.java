package com.fitset.user.domain;

import com.fitset._common.domain.BaseEntity;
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
        name = "user_favorite_exercise",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "exercise_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserFavoriteExercise extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    public UserFavoriteExercise(UUID userId, UUID exerciseId) {
        this.userId = userId;
        this.exerciseId = exerciseId;
    }
}
