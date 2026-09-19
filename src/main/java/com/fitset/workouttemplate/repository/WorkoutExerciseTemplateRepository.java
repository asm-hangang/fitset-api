package com.fitset.workouttemplate.repository;

import com.fitset.workouttemplate.entity.WorkoutExerciseTemplateEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface WorkoutExerciseTemplateRepository extends Repository<WorkoutExerciseTemplateEntity, UUID> {

    WorkoutExerciseTemplateEntity save(WorkoutExerciseTemplateEntity workoutExerciseTemplate);

    List<WorkoutExerciseTemplateEntity> findByWorkoutTemplateIdInOrderByOrderIndexAsc(
            Collection<UUID> workoutTemplateIds);

    @Modifying
    @Query("delete from WorkoutExerciseTemplateEntity e where e.workoutTemplateId = :workoutTemplateId")
    void deleteByWorkoutTemplateId(@Param("workoutTemplateId") UUID workoutTemplateId);
}
