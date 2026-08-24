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
@Table(name = "muscle")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Muscle extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String description;

    private Muscle(String slug, String name, String description) {
        this.slug = requireNonNull(slug);
        this.name = requireNonNull(name);
        this.description = requireNonNull(description);
    }

    public static Muscle create(String slug, String name, String description) {
        return new Muscle(slug, name, description);
    }
}
