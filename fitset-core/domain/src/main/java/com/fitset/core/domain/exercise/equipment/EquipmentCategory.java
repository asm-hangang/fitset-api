package com.fitset.core.domain.exercise.equipment;

import com.fitset.core.domain.common.BaseEntity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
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
public class EquipmentCategory extends BaseEntity {

    private static final int MAX_TEXT_LENGTH = 255;

    @Column(nullable = false, unique = true)
    private String thumbnailKey;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String description;

    public EquipmentCategory(String thumbnailKey, String name, String description) {
        this.thumbnailKey = thumbnailKey;
        this.name = name;
        this.description = description;
    }

    public void update(String name, String description) {
        verifyName(name);
        verifyDescription(description);
        this.name = name;
        this.description = description;
        markUpdated();
    }

    private static void verifyName(String name) {
        if (name.isBlank() || name.length() > MAX_TEXT_LENGTH) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    private static void verifyDescription(String description) {
        if (description.isBlank() || description.length() > MAX_TEXT_LENGTH) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    public void changeThumbnail(String thumbnailKey) {
        this.thumbnailKey = thumbnailKey;
        markUpdated();
    }
}
