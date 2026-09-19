package com.fitset.exercise.entity;

import com.fitset.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "muscle")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MuscleEntity extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String thumbnailKey;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String description;

    public MuscleEntity(String thumbnailKey, String name, String description) {
        this.thumbnailKey = thumbnailKey;
        this.name = name;
        this.description = description;
    }
}
