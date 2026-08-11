package com.fitset.exercise.repository;

import com.fitset.exercise.domain.Muscle;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface MuscleRepository extends Repository<Muscle, UUID> {

    List<Muscle> findAll();

    List<Muscle> findAllByIdIn(Collection<UUID> ids);

    long countByIdIn(Collection<UUID> ids);
}
