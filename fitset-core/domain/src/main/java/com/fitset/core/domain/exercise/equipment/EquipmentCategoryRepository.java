package com.fitset.core.domain.exercise.equipment;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface EquipmentCategoryRepository extends Repository<EquipmentCategory, UUID> {

    List<EquipmentCategory> findAll();

    List<EquipmentCategory> findAllByIdIn(Collection<UUID> ids);

    Optional<EquipmentCategory> findById(UUID id);

    default EquipmentCategory getById(UUID id) {
        return findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.EQUIPMENT_NOT_FOUND));
    }

    boolean existsById(UUID id);

    default void verifyExistsById(UUID id) {
        if (!existsById(id)) {
            throw new FitsetClientErrorException(ClientErrorCode.EQUIPMENT_NOT_FOUND);
        }
    }

    EquipmentCategory save(EquipmentCategory equipment);
}
