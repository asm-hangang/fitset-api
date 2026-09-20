package com.fitset.exercise.domain;

import com.fitset._common.domain.BaseEntity;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "muscle")
@AttributeOverride(name = "id", column = @Column(name = "muscle_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Muscle extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String thumbnailKey;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private int recoveryHalfLifeHours;

    public Muscle(String thumbnailKey, String name, String description, int recoveryHalfLifeHours) {
        this.thumbnailKey = thumbnailKey;
        this.name = name;
        this.description = description;
        this.recoveryHalfLifeHours = recoveryHalfLifeHours;
    }
}
