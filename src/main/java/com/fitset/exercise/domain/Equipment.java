package com.fitset.exercise.domain;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

/**
 * 장비 마스터. 필터·종목 장비 참조에 쓰인다.
 */
@Entity
@Table(name = "equipment")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Equipment {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(name = "thumbnail_url", nullable = false)
    private String thumbnailUrl;

    private Equipment(String name, String thumbnailUrl) {
        this.name = name;
        this.thumbnailUrl = thumbnailUrl;
    }

    public static Equipment create(String name, String thumbnailUrl) {
        if (name == null || name.isBlank() || thumbnailUrl == null || thumbnailUrl.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        return new Equipment(name, thumbnailUrl);
    }
}
