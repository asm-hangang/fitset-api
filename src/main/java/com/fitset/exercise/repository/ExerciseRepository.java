package com.fitset.exercise.repository;

import com.fitset.exercise.entity.ExerciseEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface ExerciseRepository extends Repository<ExerciseEntity, UUID> {

    List<ExerciseEntity> findAll();

    List<ExerciseEntity> findAllByIdIn(Collection<UUID> ids);

    long countByIdIn(Collection<UUID> ids);

    Optional<ExerciseEntity> findById(UUID id);
}
