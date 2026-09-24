package com.fitset.workouttemplate.repository;

import com.fitset.workouttemplate.domain.WorkoutTemplate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface WorkoutTemplateRepository extends Repository<WorkoutTemplate, UUID> {

    Optional<WorkoutTemplate> findById(UUID id);

    boolean existsById(UUID id);

    WorkoutTemplate save(WorkoutTemplate workoutTemplate);

    void delete(WorkoutTemplate workoutTemplate);

    void deleteAllByUserId(UUID userId);
}
