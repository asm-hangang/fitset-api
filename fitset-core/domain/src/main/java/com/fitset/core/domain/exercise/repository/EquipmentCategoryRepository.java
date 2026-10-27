package com.fitset.core.domain.exercise.repository;

import com.fitset.core.domain.exercise.EquipmentCategory;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface EquipmentCategoryRepository extends Repository<EquipmentCategory, UUID> {

    List<EquipmentCategory> findAll();

    List<EquipmentCategory> findAllByIdIn(Collection<UUID> ids);

    Optional<EquipmentCategory> findById(UUID id);

    boolean existsById(UUID id);

    EquipmentCategory save(EquipmentCategory equipment);
}
