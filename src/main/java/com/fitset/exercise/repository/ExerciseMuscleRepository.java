package com.fitset.exercise.repository;

import com.fitset.exercise.domain.ExerciseMuscle;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface ExerciseMuscleRepository extends Repository<ExerciseMuscle, UUID> {

    List<ExerciseMuscle> findByExerciseIdIn(Collection<UUID> exerciseIds);
}
