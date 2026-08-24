package com.fitset.workouttemplate.service;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.implement.ExerciseReader;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.domain.WorkoutTemplateExercise;
import com.fitset.workouttemplate.dto.WorkoutTemplateCommitRequest;
import com.fitset.workouttemplate.dto.WorkoutTemplateCommitRequest.InnerExerciseRequest;
import com.fitset.workouttemplate.dto.WorkoutTemplateCommitRequest.InnerSetRequest;
import com.fitset.workouttemplate.dto.WorkoutTemplateDetailResponse;
import com.fitset.workouttemplate.dto.WorkoutTemplateSummaryResponse;
import com.fitset.workouttemplate.implement.WorkoutTemplateReader;
import com.fitset.workouttemplate.repository.WorkoutTemplateRepository;
import java.math.BigDecimal;
import java.util.List;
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
    private final WorkoutTemplateRepository workoutTemplateRepository;
    private final ExerciseReader exerciseReader;

    public List<WorkoutTemplateSummaryResponse> getWorkoutTemplates(UUID loginUserId) {
        return workoutTemplateReader.readAllOwnedBy(loginUserId).stream()
                .map(WorkoutTemplateSummaryResponse::from)
                .toList();
    }

    public WorkoutTemplateDetailResponse getWorkoutTemplate(UUID loginUserId, UUID workoutTemplateId) {
        WorkoutTemplate workoutTemplate = workoutTemplateReader.read(workoutTemplateId);
        workoutTemplate.verifyOwner(loginUserId);

        return WorkoutTemplateDetailResponse.from(workoutTemplate, exerciseReader.readAllByIds(workoutTemplate.exerciseIds()));
    }

    @Transactional
    public WorkoutTemplateDetailResponse createWorkoutTemplate(UUID loginUserId, WorkoutTemplateCommitRequest request) {
        Map<UUID, Exercise> exercises = exerciseReader.readAllByIds(request.exerciseIds());

        WorkoutTemplate workoutTemplate = newWorkoutTemplate(loginUserId, request);
        workoutTemplateRepository.save(workoutTemplate);

        return WorkoutTemplateDetailResponse.from(workoutTemplate, exercises);
    }

    @Transactional
    public WorkoutTemplateDetailResponse replaceWorkoutTemplate(UUID loginUserId, UUID workoutTemplateId, WorkoutTemplateCommitRequest request) {
        WorkoutTemplate workoutTemplate = workoutTemplateReader.read(workoutTemplateId);
        workoutTemplate.verifyOwner(loginUserId);
        Map<UUID, Exercise> exercises = exerciseReader.readAllByIds(request.exerciseIds());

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
            WorkoutTemplateExercise added = workoutTemplate.addExercise(exercise.exerciseId());
            for (InnerSetRequest set : exercise.sets()) {
                added.addSet(
                        set.defaultWeight() == null ? BigDecimal.ZERO : set.defaultWeight(),
                        set.targetReps() == null ? 0 : set.targetReps(),
                        set.targetDurationSeconds() == null ? 0 : set.targetDurationSeconds());
            }
        }
    }
}
