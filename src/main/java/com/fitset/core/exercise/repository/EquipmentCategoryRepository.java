package com.fitset.core.exercise.repository;

import com.fitset.core.exercise.domain.EquipmentCategory;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipmentCategoryRepository extends JpaRepository<EquipmentCategory, UUID> {}
