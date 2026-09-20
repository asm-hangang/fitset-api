package com.fitset.workouttemplate.component;

import static java.util.stream.Collectors.groupingBy;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.common.page.PageQuery;
import com.fitset.common.dto.PaginationResponse;
import com.fitset.workouttemplate.domain.WorkoutExerciseSetTemplate;
import com.fitset.workouttemplate.domain.WorkoutExerciseTemplate;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.entity.WorkoutExerciseSetTemplateEntity;
import com.fitset.workouttemplate.entity.WorkoutExerciseTemplateEntity;
import com.fitset.workouttemplate.entity.WorkoutTemplateEntity;
import com.fitset.workouttemplate.repository.WorkoutExerciseSetTemplateRepository;
import com.fitset.workouttemplate.repository.WorkoutExerciseTemplateRepository;
import com.fitset.workouttemplate.repository.WorkoutTemplateRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkoutTemplateFinder {

    private final WorkoutTemplateRepository workoutTemplateRepository;
    private final WorkoutExerciseTemplateRepository workoutExerciseTemplateRepository;
    private final WorkoutExerciseSetTemplateRepository workoutExerciseSetTemplateRepository;

    public WorkoutTemplate read(UUID workoutTemplateId) {
        return workoutTemplateRepository.findById(workoutTemplateId)
                .map(entity -> readAll(List.of(entity)).getFirst())
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
    }

    public PaginationResponse<WorkoutTemplate> findPageOwnedBy(UUID userId, PageQuery query) {
        Slice<WorkoutTemplateEntity> page =
                workoutTemplateRepository.findPageByUserId(userId, query.toPageRequest());

        return new PaginationResponse<>(readAll(page.getContent()), page.hasNext());
    }

    private List<WorkoutTemplate> readAll(List<WorkoutTemplateEntity> entities) {
        if (entities.isEmpty()) {
            return List.of();
        }
        List<UUID> workoutTemplateIds = entities.stream().map(WorkoutTemplateEntity::getId).toList();
        Map<UUID, List<WorkoutExerciseTemplateEntity>> exercisesByWorkoutTemplateId =
                workoutExerciseTemplateRepository
                        .findByWorkoutTemplateIdInOrderBySortOrderAsc(workoutTemplateIds).stream()
                        .collect(groupingBy(WorkoutExerciseTemplateEntity::getWorkoutTemplateId));
        Map<UUID, List<WorkoutExerciseSetTemplateEntity>> setsByWorkoutExerciseTemplateId =
                workoutExerciseSetTemplateRepository.findByWorkoutTemplateIds(workoutTemplateIds).stream()
                        .collect(groupingBy(WorkoutExerciseSetTemplateEntity::getWorkoutExerciseTemplateId));
        return entities.stream()
                .map(entity -> toWorkoutTemplate(entity,
                        exercisesByWorkoutTemplateId.getOrDefault(entity.getId(), List.of()).stream()
                                .map(exercise -> toWorkoutExerciseTemplate(
                                        exercise, setsOf(setsByWorkoutExerciseTemplateId, exercise)))
                                .toList()))
                .toList();
    }

    private WorkoutTemplate toWorkoutTemplate(
            WorkoutTemplateEntity entity,
            List<WorkoutExerciseTemplate> exercises
    ) {
        return new WorkoutTemplate(entity.getId(), entity.getUserId(), entity.getName(),
                entity.isAiGenerated(), entity.getUpdatedAt(), exercises);
    }

    private WorkoutExerciseTemplate toWorkoutExerciseTemplate(
            WorkoutExerciseTemplateEntity entity,
            List<WorkoutExerciseSetTemplate> sets
    ) {
        return new WorkoutExerciseTemplate(entity.getId(), entity.getExerciseId(), sets);
    }

    private List<WorkoutExerciseSetTemplate> setsOf(
            Map<UUID, List<WorkoutExerciseSetTemplateEntity>> setsByWorkoutExerciseTemplateId,
            WorkoutExerciseTemplateEntity exercise
    ) {
        return setsByWorkoutExerciseTemplateId.getOrDefault(exercise.getId(), List.of()).stream()
                .map(set -> new WorkoutExerciseSetTemplate(
                        set.getId(), set.getDefaultWeight(), set.getTargetReps(), set.getTargetDuration()))
                .toList();
    }

}
