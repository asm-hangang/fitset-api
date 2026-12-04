package com.fitset.core.training.facade;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.training.domain.Routine;
import com.fitset.core.training.domain.RoutineLastPerformed;
import com.fitset.core.training.dto.CreateRoutineRequest;
import com.fitset.core.training.dto.CreateRoutineResponse;
import com.fitset.core.training.dto.RoutineDetailResponse;
import com.fitset.core.training.dto.RoutineListResponse;
import com.fitset.core.training.dto.UpdateRoutineRequest;
import com.fitset.core.training.service.RoutineService;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class RoutineFacade {

    private final RoutineService routineService;
    private final ExerciseService exerciseService;

    @Transactional(readOnly = true)
    public RoutineListResponse getRoutines(UUID loginUserId, @Nullable Instant updatedSince, PageQuery pageQuery) {
        Slice<Routine> routines = routineService.getRoutinePage(loginUserId, updatedSince, pageQuery);
        List<RoutineLastPerformed> lastPerformed = routineService.getLastPerformedByRoutineIds(routineIdsOf(routines));
        List<Exercise> exercises = exerciseService.getExercisesByIds(exerciseIdsOf(routines));

        return RoutineListResponse.of(routines, lastPerformed, exercises);
    }

    @Transactional(readOnly = true)
    public RoutineDetailResponse getRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineService.getOwnedRoutine(loginUserId, routineId);
        List<Exercise> exercises = exerciseService.getExercisesByIds(routine.exerciseIds());

        return RoutineDetailResponse.of(routine, exercises);
    }

    @Transactional
    public CreateRoutineResponse createRoutine(UUID loginUserId, CreateRoutineRequest request) {
        Routine created = routineService.findByUserIdAndClientId(loginUserId, request.clientId());
        if (created != null) {
            created.verifyNotDeleted();
            return CreateRoutineResponse.from(created);
        }

        exerciseService.verifyAllExercisesExist(request.exerciseIds());

        return routineService.createRoutine(loginUserId, request);
    }

    @Transactional
    public void updateRoutine(UUID loginUserId, UUID routineId, UpdateRoutineRequest request) {
        routineService.getOwnedRoutine(loginUserId, routineId);
        exerciseService.verifyAllExercisesExist(request.exerciseIds());

        routineService.updateRoutine(loginUserId, routineId, request);
    }

    @Transactional
    public void deleteRoutine(UUID loginUserId, UUID routineId) {
        routineService.deleteRoutine(loginUserId, routineId);
    }

    private static List<UUID> routineIdsOf(Slice<Routine> routines) {
        return routines.getContent().stream().map(Routine::getId).toList();
    }

    private static Set<UUID> exerciseIdsOf(Slice<Routine> routines) {
        return routines.getContent().stream()
                .flatMap(routine -> routine.exerciseIds().stream())
                .collect(toUnmodifiableSet());
    }
}
