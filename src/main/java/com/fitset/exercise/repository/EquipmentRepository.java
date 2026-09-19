package com.fitset.exercise.repository;

import com.fitset.exercise.entity.EquipmentEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface EquipmentRepository extends Repository<EquipmentEntity, UUID> {

    List<EquipmentEntity> findAll();

    List<EquipmentEntity> findAllByIdIn(Collection<UUID> ids);

    Optional<EquipmentEntity> findById(UUID id);
}
