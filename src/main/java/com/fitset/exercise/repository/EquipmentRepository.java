package com.fitset.exercise.repository;

import com.fitset.exercise.domain.Equipment;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface EquipmentRepository extends Repository<Equipment, UUID> {

    List<Equipment> findAll();
}
