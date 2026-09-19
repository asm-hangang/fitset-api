package com.fitset.workouttemplate.repository;

import com.fitset.workouttemplate.entity.WorkoutTemplateEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface WorkoutTemplateRepository extends Repository<WorkoutTemplateEntity, UUID> {

    @Query("""
            select t from WorkoutTemplateEntity t
            where t.userId = :userId
            order by t.updatedAt desc, t.id desc
            """)
    Slice<WorkoutTemplateEntity> findPageByUserId(@Param("userId") UUID userId, Pageable pageable);

    Optional<WorkoutTemplateEntity> findById(UUID id);

    boolean existsById(UUID id);

    WorkoutTemplateEntity save(WorkoutTemplateEntity workoutTemplate);

    void deleteById(UUID id);
}
