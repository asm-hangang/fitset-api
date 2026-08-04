package com.fitset.routine.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.domain.RoutineExercise;
import com.fitset.routine.dto.RoutineCommitRequest;
import com.fitset.routine.dto.RoutineCommitRequest.ExerciseRequest;
import com.fitset.routine.dto.RoutineCommitRequest.SetRequest;
import com.fitset.routine.dto.RoutineDetailResponse;
import com.fitset.routine.repository.RoutineRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class RoutineCommandService {

    private final RoutineRepository routineRepository;
    private final ExerciseRepository exerciseRepository;

    public RoutineDetailResponse createRoutine(UUID loginUserId, RoutineCommitRequest request) {
        Routine routine = Routine.create(loginUserId, request.name(), Boolean.TRUE.equals(request.isAiGenerated()));
        applySnapshot(routine, request);
        routineRepository.saveAndFlush(routine);
        return RoutineDetailResponse.from(routine);
    }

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

    public void deleteRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineRepository.findById(routineId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        routine.verifyOwner(loginUserId);
        routineRepository.delete(routine);
    }

    private void applySnapshot(Routine routine, RoutineCommitRequest request) {
        for (int i = 0; i < request.exercises().size(); i++) {
            ExerciseRequest exerciseRequest = request.exercises().get(i);
            Exercise exercise = exerciseRepository.findById(exerciseRequest.exerciseId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));
            RoutineExercise routineExercise = routine.addExercise(exercise, i);
            for (int j = 0; j < exerciseRequest.sets().size(); j++) {
                SetRequest setRequest = exerciseRequest.sets().get(j);
                routineExercise.addSet(
                        j, setRequest.defaultWeight(), setRequest.targetReps(), setRequest.targetDurationSeconds());
            }
        }
    }
}
