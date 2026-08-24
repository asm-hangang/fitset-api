package com.fitset.workouthistory.service;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.implement.ExerciseReader;
import com.fitset.workouttemplate.implement.WorkoutTemplateValidator;
import com.fitset.workouthistory.domain.WorkoutHistory;
import com.fitset.workouthistory.domain.WorkoutHistoryExercise;
import com.fitset.workouthistory.dto.WorkoutHistoryCommitRequest;
import com.fitset.workouthistory.dto.WorkoutHistoryCommitRequest.InnerExerciseRequest;
import com.fitset.workouthistory.dto.WorkoutHistoryCommitRequest.InnerSetRequest;
import com.fitset.workouthistory.dto.WorkoutHistoryDetailResponse;
import com.fitset.workouthistory.dto.WorkoutHistorySummaryResponse;
import com.fitset.workouthistory.implement.WorkoutHistoryReader;
import com.fitset.workouthistory.repository.WorkoutHistoryRepository;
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
public class WorkoutHistoryService {

    private final WorkoutHistoryReader workoutHistoryReader;
    private final WorkoutHistoryRepository workoutHistoryRepository;
    private final ExerciseReader exerciseReader;
    private final WorkoutTemplateValidator workoutTemplateValidator;

    public List<WorkoutHistorySummaryResponse> getWorkoutHistories(UUID loginUserId) {
        return workoutHistoryReader.readAllOwnedBy(loginUserId).stream()
                .map(WorkoutHistorySummaryResponse::from)
                .toList();
    }

    public WorkoutHistoryDetailResponse getWorkoutHistory(UUID loginUserId, UUID workoutHistoryId) {
        WorkoutHistory workoutHistory = workoutHistoryReader.read(workoutHistoryId);
        workoutHistory.verifyOwner(loginUserId);

        return WorkoutHistoryDetailResponse.from(workoutHistory, exerciseReader.readAllByIds(workoutHistory.exerciseIds()));
    }

    @Transactional
    public WorkoutHistoryDetailResponse createWorkoutHistory(UUID loginUserId, WorkoutHistoryCommitRequest request) {
        workoutTemplateValidator.verifyExistsIfPresent(request.routineId());
        Map<UUID, Exercise> exercises = exerciseReader.readAllByIds(request.exerciseIds());

        WorkoutHistory workoutHistory = newWorkoutHistory(loginUserId, request);
        workoutHistoryRepository.save(workoutHistory);

        return WorkoutHistoryDetailResponse.from(workoutHistory, exercises);
    }

    @Transactional
    public WorkoutHistoryDetailResponse replaceWorkoutHistory(UUID loginUserId, UUID workoutHistoryId, WorkoutHistoryCommitRequest request) {
        WorkoutHistory workoutHistory = workoutHistoryReader.read(workoutHistoryId);
        workoutHistory.verifyOwner(loginUserId);
        workoutTemplateValidator.verifyExistsIfPresent(request.routineId());
        Map<UUID, Exercise> exercises = exerciseReader.readAllByIds(request.exerciseIds());

        replaceSnapshot(workoutHistory, request);
        workoutHistoryRepository.flush();

        return WorkoutHistoryDetailResponse.from(workoutHistory, exercises);
    }

    @Transactional
    public void deleteWorkoutHistory(UUID loginUserId, UUID workoutHistoryId) {
        WorkoutHistory workoutHistory = workoutHistoryReader.read(workoutHistoryId);
        workoutHistory.verifyOwner(loginUserId);

        workoutHistoryRepository.delete(workoutHistory);
    }

    private WorkoutHistory newWorkoutHistory(UUID userId, WorkoutHistoryCommitRequest request) {
        WorkoutHistory workoutHistory = WorkoutHistory.create(userId, request.routineId(), request.startedAt(), request.endedAt(),
                request.activeDurationSeconds());
        addExercises(workoutHistory, request);
        return workoutHistory;
    }

    private void replaceSnapshot(WorkoutHistory workoutHistory, WorkoutHistoryCommitRequest request) {
        workoutHistory.replaceSnapshot(request.routineId(), request.startedAt(), request.endedAt(),
                request.activeDurationSeconds());
        addExercises(workoutHistory, request);
    }

    // 생략된 필드는 0 으로 채운다. 요청이 비워 둘 수 있다는 사실은 이 경계에서 끝난다.
    private void addExercises(WorkoutHistory workoutHistory, WorkoutHistoryCommitRequest request) {
        for (InnerExerciseRequest exercise : request.exercises()) {
            WorkoutHistoryExercise added = workoutHistory.addExercise(exercise.exerciseId());
            for (InnerSetRequest set : exercise.sets()) {
                added.addSet(
                        set.weight() == null ? BigDecimal.ZERO : set.weight(),
                        set.reps() == null ? 0 : set.reps(),
                        set.durationSeconds() == null ? 0 : set.durationSeconds(),
                        set.restSeconds() == null ? 0 : set.restSeconds());
            }
        }
    }
}
