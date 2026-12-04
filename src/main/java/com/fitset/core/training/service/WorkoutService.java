package com.fitset.core.training.service;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.training.domain.Routine;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutHeartRate;
import com.fitset.core.training.domain.WorkoutMonth;
import com.fitset.core.training.dto.CreateWorkoutRequest;
import com.fitset.core.training.dto.CreateWorkoutResponse;
import com.fitset.core.training.dto.UpdateWorkoutRequest;
import com.fitset.core.training.dto.WorkoutListResponse;
import com.fitset.core.training.event.WorkoutChangedEvent;
import com.fitset.core.training.event.WorkoutDeletedEvent;
import com.fitset.core.training.event.WorkoutRecordedEvent;
import com.fitset.core.training.event.WorkoutUpdatedEvent;
import com.fitset.core.training.repository.RoutineRepository;
import com.fitset.core.training.repository.WorkoutExerciseSetRepository;
import com.fitset.core.training.repository.WorkoutHeartRateRepository;
import com.fitset.core.training.repository.WorkoutQueryDslRepository;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.time.YearMonth;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkoutService {

    private final WorkoutRepository workoutRepository;
    private final WorkoutQueryDslRepository workoutQueryDslRepository;
    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final RoutineRepository routineRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public WorkoutListResponse getWorkouts(
            UUID loginUserId,
            @Nullable YearMonth yearMonth,
            @Nullable UUID routineId,
            @Nullable Instant updatedSince,
            PageQuery pageQuery) {
        WorkoutMonth month = yearMonth == null ? null : WorkoutMonth.of(yearMonth);
        Slice<Workout> workouts =
                workoutQueryDslRepository.findPage(loginUserId, month, routineId, updatedSince, pageQuery);

        List<UUID> linkedRoutineIds = workouts.getContent().stream()
                .map(Workout::getRoutineId)
                .filter(Objects::nonNull)
                .toList();
        List<Routine> routines = routineRepository.findAllByIdIn(linkedRoutineIds);

        return WorkoutListResponse.of(workouts, routines);
    }

    @Transactional(readOnly = true)
    public Workout getWorkoutById(UUID workoutId) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(workoutId);
        workout.setCount();

        return workout;
    }

    @Transactional(readOnly = true)
    public List<Workout> getWorkoutsByIds(Collection<UUID> workoutIds) {
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIds);
        workouts.forEach(Workout::setCount);

        return workouts;
    }

    @Transactional(readOnly = true)
    public List<UUID> getPersonalRecordIds(UUID userId, Collection<UUID> exerciseIds) {
        return workoutExerciseSetRepository.findPersonalRecordIdsByUserIdAndExerciseIdIn(userId, exerciseIds);
    }

    @Transactional(readOnly = true)
    public List<Instant> getStartedAtsByUserId(UUID userId) {
        return workoutRepository.findStartedAtByUserId(userId);
    }

    @Transactional(readOnly = true)
    public long countAll() {
        return workoutRepository.countByDeletedAtIsNull();
    }

    @Transactional(readOnly = true)
    public long countByUserId(UUID userId) {
        return workoutRepository.countByUserIdAndDeletedAtIsNull(userId);
    }

    @Transactional(readOnly = true)
    public @Nullable WorkoutHeartRate findHeartRate(UUID workoutId) {
        return workoutHeartRateRepository.findByWorkoutId(workoutId).orElse(null);
    }

    @Transactional(readOnly = true)
    public @Nullable Workout findByUserIdAndClientId(UUID loginUserId, UUID clientId) {
        return workoutRepository.findByUserIdAndClientId(loginUserId, clientId).orElse(null);
    }

    @Transactional(readOnly = true)
    public Workout getOwnedWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(workoutId);
        workout.verifyOwner(loginUserId);

        return workout;
    }

    @Transactional(readOnly = true)
    public void verifyLinkedRoutineExists(@Nullable UUID routineId) {
        if (routineId != null) {
            routineRepository.verifyExistsByIdAndDeletedAtIsNull(routineId);
        }
    }

    @Transactional
    public CreateWorkoutResponse createWorkout(
            UUID loginUserId, CreateWorkoutRequest request, List<Exercise> exercises) {
        verifyLinkedRoutineExists(request.routineId());

        Workout workout = workoutRepository.save(request.toWorkout(loginUserId, exercises));
        request.toHeartRate(workout).ifPresent(workoutHeartRateRepository::save);

        eventPublisher.publishEvent(new WorkoutRecordedEvent(workout, request.toShare()));
        eventPublisher.publishEvent(new WorkoutChangedEvent(loginUserId));

        return CreateWorkoutResponse.from(workout);
    }

    @Transactional
    public void updateWorkout(
            UUID loginUserId, UUID workoutId, UpdateWorkoutRequest request, List<Exercise> exercises) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(workoutId);
        workout.verifyOwner(loginUserId);

        verifyLinkedRoutineExists(request.routineId());

        Workout replacement = request.toWorkout(workout.getUserId(), workout.getClientId(), exercises);

        workout.replaceWith(replacement);
        eventPublisher.publishEvent(new WorkoutUpdatedEvent(workoutId));
        eventPublisher.publishEvent(new WorkoutChangedEvent(loginUserId));
    }

    @Transactional
    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(workoutId);
        workout.verifyOwner(loginUserId);

        workout.delete();
        workoutHeartRateRepository.deleteByWorkoutId(workoutId);
        eventPublisher.publishEvent(new WorkoutDeletedEvent(workoutId));
        eventPublisher.publishEvent(new WorkoutChangedEvent(loginUserId));
    }

    @Transactional
    public void deleteAllOf(UUID userId) {
        workoutHeartRateRepository.deleteAllByUserId(userId);
        workoutRepository.deleteAllByUserId(userId);
        routineRepository.deleteAllByUserId(userId);
        eventPublisher.publishEvent(new WorkoutChangedEvent(userId));
    }
}
