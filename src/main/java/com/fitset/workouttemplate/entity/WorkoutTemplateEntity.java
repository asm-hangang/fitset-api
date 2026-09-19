package com.fitset.workouttemplate.entity;

import com.fitset.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "workout_template")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutTemplateEntity extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String name;

    @Column(name = "is_ai_generated", nullable = false)
    private boolean aiGenerated;

    public WorkoutTemplateEntity(UUID userId, String name, boolean aiGenerated) {
        this.userId = userId;
        this.name = name;
        this.aiGenerated = aiGenerated;
    }

    public void apply(String name, boolean aiGenerated) {
        this.name = name;
        this.aiGenerated = aiGenerated;
    }
}
