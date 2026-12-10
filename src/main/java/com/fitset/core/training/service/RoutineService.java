package com.fitset.core.training.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.training.domain.Routine;
import com.fitset.core.training.domain.RoutineLastPerformed;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.dto.CreateRoutineRequest;
import com.fitset.core.training.dto.CreateRoutineResponse;
import com.fitset.core.training.dto.RoutineDetailResponse;
import com.fitset.core.training.dto.RoutineListResponse;
import com.fitset.core.training.dto.UpdateRoutineRequest;
import com.fitset.core.training.repository.RoutineRepository;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.global.common.PageQuery;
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

    private final RoutineRepository routineRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseRepository exerciseRepository;

    @Transactional(readOnly = true)
    public RoutineListResponse getRoutines(UUID loginUserId, @Nullable Instant updatedSince, PageQuery pageQuery) {
        Slice<Routine> routines = findRoutinePage(loginUserId, updatedSince, pageQuery);
        List<RoutineLastPerformed> lastPerformed =
                workoutRepository.findLastPerformedByRoutineIdIn(routineIdsOf(routines));
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(exerciseIdsOf(routines));

        return RoutineListResponse.of(routines, lastPerformed, exercises);
    }

    @Transactional(readOnly = true)
    public RoutineDetailResponse getRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineRepository.getByIdAndDeletedAtIsNull(routineId);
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

        exerciseRepository.verifyAllExistByIdIn(request.exerciseIds());
        Routine routine = routineRepository.save(request.toRoutine(loginUserId));

        return CreateRoutineResponse.from(routine);
    }

    @Transactional
    public void updateRoutine(UUID loginUserId, UUID routineId, UpdateRoutineRequest request) {
        Routine routine = routineRepository.getByIdAndDeletedAtIsNull(routineId);
        routine.verifyOwner(loginUserId);
        exerciseRepository.verifyAllExistByIdIn(request.exerciseIds());

        Routine replacement = request.toRoutine(routine.getUserId(), routine.getClientId());

        routine.replaceWith(replacement);
    }

    @Transactional
    public void deleteRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineRepository.getByIdAndDeletedAtIsNull(routineId);
        routine.verifyOwner(loginUserId);

        routine.delete();
        List<Workout> workouts = workoutRepository.findAllByRoutineId(routineId);
        workouts.forEach(Workout::unlinkRoutine);
    }

    private Slice<Routine> findRoutinePage(UUID loginUserId, @Nullable Instant updatedSince, PageQuery pageQuery) {
        PageRequest pageRequest = pageQuery.toPageRequest();
        return updatedSince == null
                ? routineRepository.findAllByUserIdAndDeletedAtIsNullOrderByUpdatedAtDescIdDesc(
                        loginUserId, pageRequest)
                : routineRepository.findAllByUserIdAndUpdatedAtGreaterThanOrderByUpdatedAtAscIdAsc(
                        loginUserId, updatedSince, pageRequest);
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
