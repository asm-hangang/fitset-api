package com.fitset.exercise.equipment;

import com.fitset.common.DataAccess;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

@DataAccess
public interface EquipmentRepository extends Repository<Equipment, UUID> {

    List<Equipment> findAll();

    List<Equipment> findAllByIdIn(Collection<UUID> ids);

    Optional<Equipment> findById(UUID id);
}
