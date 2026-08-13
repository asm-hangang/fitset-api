package com.fitset.exercise.equipment;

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

    private Equipment(String slug, String name) {
        this.slug = requireNonNull(slug);
        this.name = requireNonNull(name);
    }

    public static Equipment create(String slug, String name) {
        return new Equipment(slug, name);
    }
}
