package com.fitset.routine.service;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.implement.ExerciseReader;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.domain.RoutineExercise;
import com.fitset.routine.dto.RoutineCommitRequest;
import com.fitset.routine.dto.RoutineCommitRequest.InnerExerciseRequest;
import com.fitset.routine.dto.RoutineCommitRequest.InnerSetRequest;
import com.fitset.routine.dto.RoutineDetailResponse;
import com.fitset.routine.dto.RoutineSummaryResponse;
import com.fitset.routine.implement.RoutineReader;
import com.fitset.routine.repository.RoutineRepository;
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
public class RoutineService {

    private final RoutineReader routineReader;
    private final RoutineRepository routineRepository;
    private final ExerciseReader exerciseReader;

    public List<RoutineSummaryResponse> getRoutines(UUID loginUserId) {
        return routineReader.readAllOwnedBy(loginUserId).stream()
                .map(RoutineSummaryResponse::from)
                .toList();
    }

    public RoutineDetailResponse getRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineReader.read(routineId);
        routine.verifyOwner(loginUserId);

        return RoutineDetailResponse.from(routine, exerciseReader.readAllByIds(routine.exerciseIds()));
    }

    @Transactional
    public RoutineDetailResponse createRoutine(UUID loginUserId, RoutineCommitRequest request) {
        Map<UUID, Exercise> exercises = exerciseReader.readAllByIds(request.exerciseIds());

        Routine routine = newRoutine(loginUserId, request);
        routineRepository.save(routine);

        return RoutineDetailResponse.from(routine, exercises);
    }

    @Transactional
    public RoutineDetailResponse replaceRoutine(UUID loginUserId, UUID routineId, RoutineCommitRequest request) {
        Routine routine = routineReader.read(routineId);
        routine.verifyOwner(loginUserId);
        Map<UUID, Exercise> exercises = exerciseReader.readAllByIds(request.exerciseIds());

        replaceSnapshot(routine, request);
        routineRepository.flush();

        return RoutineDetailResponse.from(routine, exercises);
    }

    @Transactional
    public void deleteRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineReader.read(routineId);
        routine.verifyOwner(loginUserId);

        routineRepository.delete(routine);
    }

    private Routine newRoutine(UUID userId, RoutineCommitRequest request) {
        Routine routine = Routine.create(userId, request.name(), Boolean.TRUE.equals(request.isAiGenerated()));
        addExercises(routine, request);
        return routine;
    }

    private void replaceSnapshot(Routine routine, RoutineCommitRequest request) {
        routine.replaceSnapshot(request.name(), Boolean.TRUE.equals(request.isAiGenerated()));
        addExercises(routine, request);
    }

    // 생략된 필드는 0 으로 채운다. 요청이 비워 둘 수 있다는 사실은 이 경계에서 끝난다.
    private void addExercises(Routine routine, RoutineCommitRequest request) {
        for (InnerExerciseRequest exercise : request.exercises()) {
            RoutineExercise added = routine.addExercise(exercise.exerciseId());
            for (InnerSetRequest set : exercise.sets()) {
                added.addSet(
                        set.defaultWeight() == null ? BigDecimal.ZERO : set.defaultWeight(),
                        set.targetReps() == null ? 0 : set.targetReps(),
                        set.targetDurationSeconds() == null ? 0 : set.targetDurationSeconds());
            }
        }
    }
}
