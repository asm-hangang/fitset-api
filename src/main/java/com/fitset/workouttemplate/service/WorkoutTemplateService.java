package com.fitset.workouttemplate.service;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.common.dto.PaginationResponse;
import com.fitset.common.page.PageQuery;
import com.fitset.exercise.entity.ExerciseEntity;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.dto.CreateWorkoutTemplateRequest;
import com.fitset.workouttemplate.dto.WorkoutTemplateDetailResponse;
import com.fitset.workouttemplate.dto.WorkoutTemplateSummaryResponse;
import com.fitset.workouttemplate.repository.WorkoutTemplateRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutTemplateService {

    private final WorkoutTemplateRepository workoutTemplateRepository;
    private final ExerciseRepository exerciseRepository;

    public PaginationResponse<WorkoutTemplateSummaryResponse> getWorkoutTemplates(
            UUID loginUserId,
            int page,
            int limit
    ) {
        Slice<WorkoutTemplate> found =
                workoutTemplateRepository.findPageByUserId(loginUserId, PageQuery.of(page, limit).toPageRequest());

        return new PaginationResponse<>(
                found.getContent().stream().map(WorkoutTemplateSummaryResponse::of).toList(), found.hasNext());
    }

    public WorkoutTemplateDetailResponse getWorkoutTemplate(UUID loginUserId, UUID workoutTemplateId) {
        WorkoutTemplate found = workoutTemplateRepository.findById(workoutTemplateId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        found.verifyOwner(loginUserId);
        List<ExerciseEntity> exercises = exerciseRepository.findAllByIdIn(found.exerciseIds());

        return WorkoutTemplateDetailResponse.of(found, exercises);
    }

    @Transactional
    public UUID createWorkoutTemplate(UUID loginUserId, CreateWorkoutTemplateRequest request) {
        verifyExercisesExist(request.exerciseIds());

        return workoutTemplateRepository.save(request.toWorkoutTemplate(loginUserId)).getId();
    }

    @Transactional
    public void updateWorkoutTemplate(
            UUID loginUserId,
            UUID workoutTemplateId,
            CreateWorkoutTemplateRequest request
    ) {
        WorkoutTemplate workoutTemplate = workoutTemplateRepository.findById(workoutTemplateId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        workoutTemplate.verifyOwner(loginUserId);
        verifyExercisesExist(request.exerciseIds());

        workoutTemplate.replaceWith(request.toWorkoutTemplate(loginUserId));
    }

    @Transactional
    public void deleteWorkoutTemplate(UUID loginUserId, UUID workoutTemplateId) {
        WorkoutTemplate workoutTemplate = workoutTemplateRepository.findById(workoutTemplateId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        workoutTemplate.verifyOwner(loginUserId);

        workoutTemplateRepository.delete(workoutTemplate);
    }

    private void verifyExercisesExist(Set<UUID> exerciseIds) {
        if (exerciseRepository.countByIdIn(exerciseIds) != exerciseIds.size()) {
            throw new BusinessException(ErrorCode.EXERCISE_NOT_FOUND);
        }
    }
}
