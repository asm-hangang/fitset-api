package com.fitset.exercise.repository;

import com.fitset.exercise.domain.Exercise;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface ExerciseRepository extends Repository<Exercise, UUID> {

    List<Exercise> findAll();

    Optional<Exercise> findById(UUID id);

    Optional<Exercise> findBySlug(String slug);
}
