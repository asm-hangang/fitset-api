package com.fitset.exercise.domain;

import static java.util.Objects.requireNonNull;

import com.fitset.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "equipment")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Equipment extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String description;

    private Equipment(String slug, String name, String description) {
        this.slug = requireNonNull(slug);
        this.name = requireNonNull(name);
        this.description = requireNonNull(description);
    }

    public static Equipment create(String slug, String name, String description) {
        return new Equipment(slug, name, description);
    }
}
