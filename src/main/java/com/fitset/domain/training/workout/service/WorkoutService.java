package com.fitset.domain.training.workout.service;

import com.fitset.api.dto.CreateWorkoutRequest;
import com.fitset.api.dto.CreateWorkoutResponse;
import com.fitset.api.dto.UpdateWorkoutRequest;
import com.fitset.api.dto.WorkoutListResponse;
import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.exercise.ExerciseRepository;
import com.fitset.domain.training.routine.Routine;
import com.fitset.domain.training.routine.RoutineRepository;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.domain.WorkoutChangedEvent;
import com.fitset.domain.training.workout.domain.WorkoutDeletedEvent;
import com.fitset.domain.training.workout.domain.WorkoutMonth;
import com.fitset.domain.training.workout.domain.WorkoutRecordedEvent;
import com.fitset.domain.training.workout.domain.WorkoutUpdatedEvent;
import com.fitset.domain.training.workout.repository.WorkoutHeartRateRepository;
import com.fitset.domain.training.workout.repository.WorkoutQueryDslRepository;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.time.YearMonth;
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
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final RoutineRepository routineRepository;
    private final ExerciseRepository exerciseRepository;
    private final UserProfileRepository userProfileRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public WorkoutListResponse getWorkouts(
            UUID loginUserId,
            @Nullable YearMonth yearMonth,
            @Nullable UUID routineId,
            @Nullable Instant updatedSince,
            PageQuery pageQuery
    ) {
        WorkoutMonth month = yearMonth == null ? null : WorkoutMonth.of(yearMonth);
        Slice<Workout> workouts = workoutQueryDslRepository.findPage(loginUserId, month, routineId, updatedSince, pageQuery);

        List<UUID> linkedRoutineIds = workouts.getContent().stream()
                .map(Workout::getRoutineId)
                .filter(Objects::nonNull)
                .toList();
        List<Routine> routines = routineRepository.findAllByIdIn(linkedRoutineIds);

        return WorkoutListResponse.of(workouts, routines);
    }

    @Transactional
    public CreateWorkoutResponse createWorkout(UUID loginUserId, CreateWorkoutRequest request) {
        Workout created = workoutRepository.findByUserIdAndClientId(loginUserId, request.clientId()).orElse(null);
        if (created != null) {
            created.verifyNotDeleted();
            return CreateWorkoutResponse.from(created);
        }

        userProfileRepository.verifyMyProfileExists(loginUserId);
        verifyLinkedRoutineExists(request.routineId());
        List<Exercise> exercises = exerciseRepository.getAllByIdIn(request.exerciseIds());

        Workout workout = workoutRepository.save(request.toWorkout(loginUserId, exercises));
        request.toHeartRate(workout).ifPresent(workoutHeartRateRepository::save);

        eventPublisher.publishEvent(new WorkoutRecordedEvent(workout, request.toShare()));
        eventPublisher.publishEvent(new WorkoutChangedEvent(loginUserId));

        return CreateWorkoutResponse.from(workout);
    }

    @Transactional
    public void updateWorkout(UUID loginUserId, UUID workoutId, UpdateWorkoutRequest request) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(workoutId);
        workout.verifyOwner(loginUserId);

        verifyLinkedRoutineExists(request.routineId());
        List<Exercise> exercises = exerciseRepository.getAllByIdIn(request.exerciseIds());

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

    private void verifyLinkedRoutineExists(@Nullable UUID routineId) {
        if (routineId != null) {
            routineRepository.verifyExistsByIdAndDeletedAtIsNull(routineId);
        }
    }
}
