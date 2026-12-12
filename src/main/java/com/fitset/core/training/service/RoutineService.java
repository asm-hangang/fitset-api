package com.fitset.core.training.service;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.training.domain.Routine;
import com.fitset.core.training.domain.RoutineLastPerformed;
import com.fitset.core.training.domain.Routines;
import com.fitset.core.training.dto.CreateRoutineRequest;
import com.fitset.core.training.dto.CreateRoutineResponse;
import com.fitset.core.training.dto.RoutineDetailResponse;
import com.fitset.core.training.dto.RoutineListResponse;
import com.fitset.core.training.dto.UpdateRoutineRequest;
import com.fitset.core.training.repository.RoutineRepository;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RoutineService {

    private final Clock clock;

    private final RoutineRepository routineRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseRepository exerciseRepository;

    @Transactional(readOnly = true)
    public RoutineListResponse getRoutines(UUID loginUserId, @Nullable Instant updatedSince, PageQuery pageQuery) {
        Slice<Routine> routines = findRoutinePage(loginUserId, updatedSince, pageQuery);
        Routines listed = new Routines(routines.getContent());
        List<RoutineLastPerformed> lastPerformed =
                workoutRepository.findLastPerformedByUserAndRoutines(loginUserId, listed.ids());
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(listed.exerciseIds());

        return RoutineListResponse.of(routines, lastPerformed, exercises);
    }

    @Transactional(readOnly = true)
    public RoutineDetailResponse getRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineRepository
                .findWithExercisesByIdAndDeletedAtIsNull(routineId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ROUTINE_NOT_FOUND));
        routine.verifyOwner(loginUserId);
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(routine.exerciseIds());

        return RoutineDetailResponse.of(routine, exercises);
    }

    @Transactional
    public CreateRoutineResponse createRoutine(UUID loginUserId, CreateRoutineRequest request) {
        Routine created = routineRepository
                .findByUserIdAndClientId(loginUserId, request.clientId())
                .orElse(null);
        if (created != null) {
            created.verifyNotDeleted();
            return CreateRoutineResponse.from(created);
        }

        verifyExerciseIds(request.exerciseIds());
        Routine routine = routineRepository.save(request.toRoutine(loginUserId));

        return CreateRoutineResponse.from(routine);
    }

    @Transactional
    public void updateRoutine(UUID loginUserId, UUID routineId, UpdateRoutineRequest request) {
        Routine routine = requireActiveRoutine(routineId);
        Routine.Editor editor = routine.editBy(loginUserId);
        verifyExerciseIds(request.exerciseIds());

        request.applyTo(editor);
    }

    @Transactional
    public void deleteRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = requireActiveRoutine(routineId);
        Instant now = clock.instant();
        routine.deleteBy(loginUserId, now);
        workoutRepository.unlinkRoutine(routineId, now);
    }

    private Slice<Routine> findRoutinePage(UUID loginUserId, @Nullable Instant updatedSince, PageQuery pageQuery) {
        PageRequest pageRequest = pageQuery.toPageRequest();
        return updatedSince == null
                ? routineRepository.findActivePage(loginUserId, pageRequest)
                : routineRepository.findChangesSince(loginUserId, updatedSince, pageRequest);
    }

    private Routine requireActiveRoutine(UUID id) {
        return routineRepository
                .findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ROUTINE_NOT_FOUND));
    }

    private void verifyExerciseIds(Set<UUID> ids) {
        if (exerciseRepository.countByIdIn(ids) != ids.size()) {
            throw new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND);
        }
    }
}
