package com.fitset.exercise.equipment;

import com.fitset.common.BaseEntity;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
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
        this.slug = slug;
        this.name = name;
    }

    public static Equipment create(String slug, String name) {
        if (slug == null || slug.isBlank() || name == null || name.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        return new Equipment(slug, name);
    }
}
