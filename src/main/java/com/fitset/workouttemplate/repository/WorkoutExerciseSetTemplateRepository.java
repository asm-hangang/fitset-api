package com.fitset.workouttemplate.repository;

import com.fitset.workouttemplate.entity.WorkoutExerciseSetTemplateEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface WorkoutExerciseSetTemplateRepository extends Repository<WorkoutExerciseSetTemplateEntity, UUID> {

    WorkoutExerciseSetTemplateEntity save(WorkoutExerciseSetTemplateEntity workoutExerciseSetTemplate);

    @Query("""
            select s from WorkoutExerciseSetTemplateEntity s
            where s.workoutExerciseTemplateId in (
                      select e.id from WorkoutExerciseTemplateEntity e
                      where e.workoutTemplateId in :workoutTemplateIds)
            order by s.orderIndex asc
            """)
    List<WorkoutExerciseSetTemplateEntity> findByWorkoutTemplateIds(
            @Param("workoutTemplateIds") Collection<UUID> workoutTemplateIds);

    @Modifying
    @Query("""
            delete from WorkoutExerciseSetTemplateEntity s
            where s.workoutExerciseTemplateId in (
                      select e.id from WorkoutExerciseTemplateEntity e
                      where e.workoutTemplateId = :workoutTemplateId)
            """)
    void deleteByWorkoutTemplateId(@Param("workoutTemplateId") UUID workoutTemplateId);
}
