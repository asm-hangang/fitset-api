package com.fitset.core.domain.exercise.equipment;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipmentCategoryRepository extends JpaRepository<EquipmentCategory, UUID> {

    List<EquipmentCategory> findAllByIdIn(Collection<UUID> ids);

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
