package com.fitset.workouttemplate.repository;

import com.fitset.workouttemplate.domain.WorkoutTemplate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface WorkoutTemplateRepository extends Repository<WorkoutTemplate, UUID> {

    @Query("""
            select t from WorkoutTemplate t
            where t.userId = :userId
            order by t.updatedAt desc, t.id desc
            """)
    Slice<WorkoutTemplate> findPageByUserId(@Param("userId") UUID userId, Pageable pageable);

    Optional<WorkoutTemplate> findById(UUID id);

    boolean existsById(UUID id);

    WorkoutTemplate save(WorkoutTemplate workoutTemplate);

    void delete(WorkoutTemplate workoutTemplate);
}
