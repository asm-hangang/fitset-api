package com.fitset.workouttemplate.repository;

import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.dto.WorkoutTemplateSummaryResponse;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface WorkoutTemplateRepository extends Repository<WorkoutTemplate, UUID> {

    @Query("""
            select new com.fitset.workouttemplate.dto.WorkoutTemplateSummaryResponse(
                       t.id,
                       t.name,
                       t.aiGenerated,
                       cast(count(distinct e) as Integer),
                       cast(count(s) as Integer),
                       (select max(w.startedAt) from Workout w where w.workoutTemplateId = t.id),
                       t.updatedAt)
            from WorkoutTemplate t
                left join t.exercises e
                left join e.sets s
            where t.userId = :userId
            group by t.id, t.name, t.aiGenerated, t.updatedAt
            order by t.updatedAt desc, t.id desc
            """)
    Slice<WorkoutTemplateSummaryResponse> findSummaryPageByUserId(
            @Param("userId") UUID userId, Pageable pageable);

    Optional<WorkoutTemplate> findById(UUID id);

    boolean existsById(UUID id);

    WorkoutTemplate save(WorkoutTemplate workoutTemplate);

    void delete(WorkoutTemplate workoutTemplate);

    void deleteAllByUserId(UUID userId);
}
