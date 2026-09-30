package com.fitset.workouttemplate.repository;

import com.fitset.workouttemplate.domain.WorkoutTemplate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface WorkoutTemplateRepository extends Repository<WorkoutTemplate, UUID> {

    Optional<WorkoutTemplate> findByIdAndDeletedAtIsNull(UUID id);

    Optional<WorkoutTemplate> findByUserIdAndClientId(UUID userId, UUID clientId);

    boolean existsByIdAndDeletedAtIsNull(UUID id);

    WorkoutTemplate save(WorkoutTemplate workoutTemplate);

    void deleteAllByUserId(UUID userId);
}
