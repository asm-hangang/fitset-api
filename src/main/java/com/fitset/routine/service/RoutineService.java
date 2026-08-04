package com.fitset.routine.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.common.response.ListResponse;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.domain.RoutineExercise;
import com.fitset.routine.dto.RoutineCommitRequest;
import com.fitset.routine.dto.RoutineCommitRequest.InnerExerciseRequest;
import com.fitset.routine.dto.RoutineCommitRequest.InnerSetRequest;
import com.fitset.routine.dto.RoutineDetailResponse;
import com.fitset.routine.dto.RoutineSummaryResponse;
import com.fitset.routine.repository.RoutineRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoutineService {

    private final RoutineRepository routineRepository;
    private final ExerciseRepository exerciseRepository;

    public ListResponse<RoutineSummaryResponse> getRoutines(UUID loginUserId) {
        return ListResponse.of(routineRepository.findAllByUserIdOrderByUpdatedAtDesc(loginUserId).stream()
                .map(RoutineSummaryResponse::from)
                .toList());
    }

    public RoutineDetailResponse getRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineRepository.findById(routineId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        routine.verifyOwner(loginUserId);
        return RoutineDetailResponse.from(routine);
    }

    @Transactional
    public RoutineDetailResponse createRoutine(UUID loginUserId, RoutineCommitRequest request) {
        Routine routine = Routine.create(loginUserId, request.name(), Boolean.TRUE.equals(request.isAiGenerated()));
        applySnapshot(routine, request);
        routineRepository.save(routine);
        return RoutineDetailResponse.from(routine);
    }

    @Transactional
    public RoutineDetailResponse replaceRoutine(UUID loginUserId, UUID routineId, RoutineCommitRequest request) {
        Routine routine = routineRepository.findById(routineId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        routine.verifyOwner(loginUserId);
        routine.update(request.name(), Boolean.TRUE.equals(request.isAiGenerated()));
        routine.clearExercises();
        applySnapshot(routine, request);
        routineRepository.flush();
        return RoutineDetailResponse.from(routine);
    }

    @Transactional
    public void deleteRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineRepository.findById(routineId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        routine.verifyOwner(loginUserId);
        routineRepository.delete(routine);
    }

    private void applySnapshot(Routine routine, RoutineCommitRequest request) {
        for (int i = 0; i < request.exercises().size(); i++) {
            InnerExerciseRequest exerciseRequest = request.exercises().get(i);
            Exercise exercise = exerciseRepository.findById(exerciseRequest.exerciseId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));
            RoutineExercise routineExercise = routine.addExercise(exercise, i);
            for (int j = 0; j < exerciseRequest.sets().size(); j++) {
                InnerSetRequest setRequest = exerciseRequest.sets().get(j);
                routineExercise.addSet(
                        j, setRequest.defaultWeight(), setRequest.targetReps(), setRequest.targetDurationSeconds());
            }
        }
    }
}
