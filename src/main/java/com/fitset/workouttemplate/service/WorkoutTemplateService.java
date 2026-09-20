package com.fitset.workouttemplate.service;

import com.fitset.common.page.PageQuery;
import com.fitset.common.dto.PaginationResponse;
import com.fitset.exercise.component.ExerciseValidator;
import com.fitset.workouttemplate.component.WorkoutTemplateFinder;
import com.fitset.workouttemplate.component.WorkoutTemplateManager;
import com.fitset.workouttemplate.domain.NewWorkoutTemplate;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.dto.WorkoutTemplateSummaryResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutTemplateService {

    private final WorkoutTemplateFinder workoutTemplateFinder;
    private final WorkoutTemplateManager workoutTemplateManager;
    private final ExerciseValidator exerciseValidator;

    public PaginationResponse<WorkoutTemplateSummaryResponse> getWorkoutTemplates(
            UUID loginUserId,
            int page,
            int limit
    ) {
        PaginationResponse<WorkoutTemplate> found =
                workoutTemplateFinder.findPageOwnedBy(loginUserId, PageQuery.of(page, limit));

        return new PaginationResponse<>(
                found.items().stream().map(WorkoutTemplateSummaryResponse::of).toList(), found.hasNext());
    }

    public WorkoutTemplate getWorkoutTemplate(UUID loginUserId, UUID workoutTemplateId) {
        WorkoutTemplate workoutTemplate = workoutTemplateFinder.read(workoutTemplateId);
        workoutTemplate.verifyOwner(loginUserId);

        return workoutTemplate;
    }

    @Transactional
    public UUID createWorkoutTemplate(NewWorkoutTemplate newWorkoutTemplate) {
        exerciseValidator.verifyAllExist(newWorkoutTemplate.exerciseIds());

        return workoutTemplateManager.save(newWorkoutTemplate);
    }

    @Transactional
    public void updateWorkoutTemplate(
            UUID loginUserId,
            UUID workoutTemplateId,
            NewWorkoutTemplate newWorkoutTemplate
    ) {
        WorkoutTemplate workoutTemplate = workoutTemplateFinder.read(workoutTemplateId);
        workoutTemplate.verifyOwner(loginUserId);
        exerciseValidator.verifyAllExist(newWorkoutTemplate.exerciseIds());

        workoutTemplateManager.update(workoutTemplate.id(), newWorkoutTemplate);
    }

    @Transactional
    public void deleteWorkoutTemplate(UUID loginUserId, UUID workoutTemplateId) {
        WorkoutTemplate workoutTemplate = workoutTemplateFinder.read(workoutTemplateId);
        workoutTemplate.verifyOwner(loginUserId);

        workoutTemplateManager.delete(workoutTemplate.id());
    }
}
