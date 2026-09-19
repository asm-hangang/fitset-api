package com.fitset.exercise.repository;

import com.fitset.exercise.entity.ExerciseMuscleEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface ExerciseMuscleRepository extends Repository<ExerciseMuscleEntity, UUID> {

    List<ExerciseMuscleEntity> findByExerciseIdIn(Collection<UUID> exerciseIds);
}
