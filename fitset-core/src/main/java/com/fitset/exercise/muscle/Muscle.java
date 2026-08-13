package com.fitset.exercise.muscle;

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

    private Muscle(String slug, String name) {
        this.slug = requireNonNull(slug);
        this.name = requireNonNull(name);
    }

    public static Muscle create(String slug, String name) {
        return new Muscle(slug, name);
    }
}
