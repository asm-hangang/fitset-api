package com.fitset.workouttemplate;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.common.page.CursorSlice;
import com.fitset.common.page.PageQuery;
import com.fitset.exercise.ExerciseReader;
import com.fitset.exercise.domain.Exercise;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.domain.WorkoutExerciseTemplate;
import com.fitset.workouttemplate.dto.WorkoutTemplateCommitRequest.InnerExerciseRequest;
import com.fitset.workouttemplate.dto.WorkoutTemplateCommitRequest.InnerSetRequest;
import com.fitset.workouttemplate.dto.WorkoutTemplateCommitRequest;
import com.fitset.workouttemplate.dto.WorkoutTemplateDetailResponse;
import com.fitset.workouttemplate.dto.WorkoutTemplateSummaryResponse;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutTemplateService {

    private final WorkoutTemplateReader workoutTemplateReader;
    private final WorkoutTemplateFinder workoutTemplateFinder;
    private final WorkoutTemplateRepository workoutTemplateRepository;
    private final ExerciseReader exerciseReader;

    public CursorSlice<WorkoutTemplateSummaryResponse> getWorkoutTemplates(UUID loginUserId, String cursor, int limit) {
        return workoutTemplateFinder.findPageOwnedBy(loginUserId, PageQuery.of(cursor, limit))
                .map(WorkoutTemplateSummaryResponse::from);
    }

    public WorkoutTemplateDetailResponse getWorkoutTemplate(UUID loginUserId, UUID workoutTemplateId) {
        WorkoutTemplate workoutTemplate = workoutTemplateReader.read(workoutTemplateId);
        workoutTemplate.verifyOwner(loginUserId);

        return WorkoutTemplateDetailResponse.from(workoutTemplate, exercisesById(workoutTemplate.exerciseIds()));
    }

    @Transactional
    public WorkoutTemplateDetailResponse createWorkoutTemplate(UUID loginUserId, WorkoutTemplateCommitRequest request) {
        Map<UUID, Exercise> exercises = exercisesById(request.exerciseIds());

        WorkoutTemplate workoutTemplate = newWorkoutTemplate(loginUserId, request);
        workoutTemplateRepository.save(workoutTemplate);

        return WorkoutTemplateDetailResponse.from(workoutTemplate, exercises);
    }

    @Transactional
    public WorkoutTemplateDetailResponse replaceWorkoutTemplate(UUID loginUserId, UUID workoutTemplateId, WorkoutTemplateCommitRequest request) {
        WorkoutTemplate workoutTemplate = workoutTemplateReader.read(workoutTemplateId);
        workoutTemplate.verifyOwner(loginUserId);
        Map<UUID, Exercise> exercises = exercisesById(request.exerciseIds());

        replaceSnapshot(workoutTemplate, request);
        workoutTemplateRepository.flush();

        return WorkoutTemplateDetailResponse.from(workoutTemplate, exercises);
    }

    @Transactional
    public void deleteWorkoutTemplate(UUID loginUserId, UUID workoutTemplateId) {
        WorkoutTemplate workoutTemplate = workoutTemplateReader.read(workoutTemplateId);
        workoutTemplate.verifyOwner(loginUserId);

        workoutTemplateRepository.delete(workoutTemplate);
    }

    private Map<UUID, Exercise> exercisesById(Collection<UUID> exerciseIds) {
        return exerciseReader.readAllByIds(exerciseIds).stream()
                .collect(toMap(Exercise::getId, identity()));
    }

    private WorkoutTemplate newWorkoutTemplate(UUID userId, WorkoutTemplateCommitRequest request) {
        WorkoutTemplate workoutTemplate = WorkoutTemplate.create(userId, request.name(), Boolean.TRUE.equals(request.isAiGenerated()));
        addExercises(workoutTemplate, request);
        return workoutTemplate;
    }

    private void replaceSnapshot(WorkoutTemplate workoutTemplate, WorkoutTemplateCommitRequest request) {
        workoutTemplate.replaceSnapshot(request.name(), Boolean.TRUE.equals(request.isAiGenerated()));
        addExercises(workoutTemplate, request);
    }

    // 생략된 필드는 0 으로 채운다. 요청이 비워 둘 수 있다는 사실은 이 경계에서 끝난다.
    private void addExercises(WorkoutTemplate workoutTemplate, WorkoutTemplateCommitRequest request) {
        for (InnerExerciseRequest exercise : request.exercises()) {
            WorkoutExerciseTemplate added = workoutTemplate.addExercise(exercise.exerciseId());
            for (InnerSetRequest set : exercise.sets()) {
                added.addSet(
                        set.defaultWeight() == null ? BigDecimal.ZERO : set.defaultWeight(),
                        set.targetReps() == null ? 0 : set.targetReps(),
                        set.targetDuration() == null ? 0 : set.targetDuration());
            }
        }
    }
}
