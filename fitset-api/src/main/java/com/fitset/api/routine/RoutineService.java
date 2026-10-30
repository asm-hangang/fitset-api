package com.fitset.api.routine;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.routine.dto.CreateRoutineRequest;
import com.fitset.api.routine.dto.CreateRoutineResponse;
import com.fitset.api.routine.dto.RoutineDetailResponse;
import com.fitset.api.routine.dto.RoutineListResponse;
import com.fitset.api.routine.dto.UpdateRoutineRequest;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.RoutineRepository;
import com.fitset.core.domain.workout.RoutineLastPerformed;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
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
    public RoutineListResponse getRoutines(UUID loginUserId, @Nullable Instant updatedSince, int page, int limit) {
        Slice<Routine> routines = findRoutines(loginUserId, updatedSince, getPageRequest(page, limit));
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
        return routineRepository.findByUserIdAndClientId(loginUserId, request.clientId())
                .map(this::toResponseOfCreated)
                .orElseGet(() -> create(loginUserId, request));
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

    private PageRequest getPageRequest(int page, int limit) {
        return PageQuery.of(page, limit).toPageRequest();
    }

    private Slice<Routine> findRoutines(UUID loginUserId, @Nullable Instant updatedSince, PageRequest pageRequest) {
        if (updatedSince == null) {
            return routineRepository.findAllByUserIdAndDeletedAtIsNullOrderByUpdatedAtDescIdDesc(loginUserId, pageRequest);
        }

        return routineRepository.findAllByUserIdAndUpdatedAtGreaterThanOrderByUpdatedAtAscIdAsc(
                loginUserId, updatedSince, pageRequest);
    }

    private List<UUID> routineIdsOf(Slice<Routine> routines) {
        return routines.getContent().stream().map(Routine::getId).toList();
    }

    private Set<UUID> exerciseIdsOf(Slice<Routine> routines) {
        return routines.getContent().stream()
                .flatMap(routine -> routine.exerciseIds().stream())
                .collect(toUnmodifiableSet());
    }

    private CreateRoutineResponse toResponseOfCreated(Routine created) {
        created.verifyNotDeleted();
        return CreateRoutineResponse.from(created);
    }

    private CreateRoutineResponse create(UUID loginUserId, CreateRoutineRequest request) {
        exerciseRepository.verifyAllExistByIdIn(request.exerciseIds());
        Routine newRoutine = request.toRoutine(loginUserId);

        Routine routine = routineRepository.save(newRoutine);

        return CreateRoutineResponse.from(routine);
    }
}
