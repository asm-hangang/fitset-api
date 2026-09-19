package com.fitset.workouttemplate.component;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.workouttemplate.domain.NewWorkoutTemplate;
import com.fitset.workouttemplate.domain.NewWorkoutTemplate.NewWorkoutExerciseTemplate;
import com.fitset.workouttemplate.domain.NewWorkoutTemplate.NewWorkoutSetTemplate;
import com.fitset.workouttemplate.entity.WorkoutExerciseSetTemplateEntity;
import com.fitset.workouttemplate.entity.WorkoutExerciseTemplateEntity;
import com.fitset.workouttemplate.entity.WorkoutTemplateEntity;
import com.fitset.workouttemplate.repository.WorkoutExerciseSetTemplateRepository;
import com.fitset.workouttemplate.repository.WorkoutExerciseTemplateRepository;
import com.fitset.workouttemplate.repository.WorkoutTemplateRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkoutTemplateManager {

    private final WorkoutTemplateRepository workoutTemplateRepository;
    private final WorkoutExerciseTemplateRepository workoutExerciseTemplateRepository;
    private final WorkoutExerciseSetTemplateRepository workoutExerciseSetTemplateRepository;

    public UUID save(NewWorkoutTemplate newWorkoutTemplate) {
        WorkoutTemplateEntity entity = workoutTemplateRepository.save(new WorkoutTemplateEntity(
                newWorkoutTemplate.userId(), newWorkoutTemplate.name(), newWorkoutTemplate.aiGenerated()));
        saveExercises(entity.getId(), newWorkoutTemplate.exercises());

        return entity.getId();
    }

    public void update(UUID workoutTemplateId, NewWorkoutTemplate newWorkoutTemplate) {
        WorkoutTemplateEntity entity = workoutTemplateRepository.findById(workoutTemplateId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        entity.apply(newWorkoutTemplate.name(), newWorkoutTemplate.aiGenerated());
        deleteExercises(workoutTemplateId);
        saveExercises(workoutTemplateId, newWorkoutTemplate.exercises());
    }

    public void delete(UUID workoutTemplateId) {
        deleteExercises(workoutTemplateId);
        workoutTemplateRepository.deleteById(workoutTemplateId);
    }

    private void saveExercises(UUID workoutTemplateId, List<NewWorkoutExerciseTemplate> exercises) {
        int orderIndex = 0;
        for (NewWorkoutExerciseTemplate exercise : exercises) {
            WorkoutExerciseTemplateEntity entity = workoutExerciseTemplateRepository.save(
                    new WorkoutExerciseTemplateEntity(workoutTemplateId, exercise.exerciseId(), orderIndex++));
            saveSets(entity.getId(), exercise.sets());
        }
    }

    private void saveSets(UUID workoutExerciseTemplateId, List<NewWorkoutSetTemplate> sets) {
        int orderIndex = 0;
        for (NewWorkoutSetTemplate set : sets) {
            workoutExerciseSetTemplateRepository.save(new WorkoutExerciseSetTemplateEntity(
                    workoutExerciseTemplateId, orderIndex++,
                    set.defaultWeight(), set.targetReps(), set.targetDuration()));
        }
    }

    private void deleteExercises(UUID workoutTemplateId) {
        workoutExerciseSetTemplateRepository.deleteByWorkoutTemplateId(workoutTemplateId);
        workoutExerciseTemplateRepository.deleteByWorkoutTemplateId(workoutTemplateId);
    }
}
