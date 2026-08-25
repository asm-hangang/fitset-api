package com.fitset.exercise.muscle;

import com.fitset.exercise.muscle.domain.Muscle;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface MuscleRepository extends Repository<Muscle, UUID> {

    List<Muscle> findAll();

    List<Muscle> findAllByIdIn(Collection<UUID> ids);
}
