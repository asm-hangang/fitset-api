package com.fitset.exercise.muscle;

import com.fitset.common.DataAccess;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

@DataAccess
public interface MuscleRepository extends Repository<Muscle, UUID> {

    List<Muscle> findAll();

    List<Muscle> findAllByIdIn(Collection<UUID> ids);

    long countByIdIn(Collection<UUID> ids);
}
