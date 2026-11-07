package com.fitset.domain.training.routine;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.dto.CreateRoutineRequest;
import com.fitset.api.dto.CreateRoutineResponse;
import com.fitset.api.dto.RoutineDetailResponse;
import com.fitset.api.dto.RoutineListResponse;
import com.fitset.api.dto.UpdateRoutineRequest;
import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.exercise.ExerciseRepository;
import com.fitset.domain.training.workout.domain.RoutineLastPerformed;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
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
        PageRequest pageRequest = pageQuery.toPageRequest();
        Slice<Routine> routines = updatedSince == null
                ? routineRepository.findAllByUserIdAndDeletedAtIsNullOrderByUpdatedAtDescIdDesc(loginUserId, pageRequest)
                : routineRepository.findAllByUserIdAndUpdatedAtGreaterThanOrderByUpdatedAtAscIdAsc(loginUserId, updatedSince, pageRequest);

        List<UUID> routineIds = routines.getContent().stream().map(Routine::getId).toList();
        List<RoutineLastPerformed> lastPerformed = workoutRepository.findLastPerformedByRoutineIdIn(routineIds);

        Set<UUID> exerciseIds = routines.getContent().stream()
                .flatMap(routine -> routine.exerciseIds().stream())
                .collect(toUnmodifiableSet());
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(exerciseIds);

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
        Routine created = routineRepository.findByUserIdAndClientId(loginUserId, request.clientId()).orElse(null);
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
}
