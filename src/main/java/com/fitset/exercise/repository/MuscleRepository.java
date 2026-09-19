package com.fitset.exercise.repository;

import com.fitset.exercise.entity.MuscleEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface MuscleRepository extends Repository<MuscleEntity, UUID> {

    List<MuscleEntity> findAll();

    List<MuscleEntity> findAllByIdIn(Collection<UUID> ids);

    long countByIdIn(Collection<UUID> ids);
}
