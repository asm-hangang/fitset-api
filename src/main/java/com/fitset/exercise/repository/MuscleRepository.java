package com.fitset.exercise.repository;

import com.fitset.common.DataAccess;
import com.fitset.exercise.domain.Muscle;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

@DataAccess
public interface MuscleRepository extends Repository<Muscle, UUID> {

    List<Muscle> findAll();

    List<Muscle> findAllByIdIn(Collection<UUID> ids);
}
