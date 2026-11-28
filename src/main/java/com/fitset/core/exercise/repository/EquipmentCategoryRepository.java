package com.fitset.core.exercise.repository;

import com.fitset.core.exercise.domain.EquipmentCategory;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipmentCategoryRepository extends JpaRepository<EquipmentCategory, UUID> {

    default EquipmentCategory getById(UUID id) {
        return findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.EQUIPMENT_NOT_FOUND));
    }

    default void verifyExistsById(UUID id) {
        if (!existsById(id)) {
            throw new FitsetClientErrorException(ClientErrorCode.EQUIPMENT_NOT_FOUND);
        }
    }
}
