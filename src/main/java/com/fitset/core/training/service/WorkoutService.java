package com.fitset.core.training.service;

import com.fitset.core.exercise.domain.Exercises;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.training.domain.Routine;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutMonth;
import com.fitset.core.training.domain.WorkoutMuscleAnalysis;
import com.fitset.core.training.domain.WorkoutTitle;
import com.fitset.core.training.domain.Workouts;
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
import com.fitset.core.training.repository.WorkoutQueryDslRepository;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.util.Collection;
import java.util.List;
import java.util.Set;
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

    private final MeterRegistry meterRegistry;
    private final Clock clock;

    private final WorkoutRepository workoutRepository;
    private final WorkoutQueryDslRepository workoutQueryDslRepository;
    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;
    private final RoutineRepository routineRepository;
    private final ExerciseRepository exerciseRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final UserProfileRepository userProfileRepository;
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

        Workouts listed = new Workouts(workouts.getContent());
        List<Routine> routines = routineRepository.findAllByIdIn(listed.routineIds());

        return WorkoutListResponse.of(workouts, routines);
    }

    @Transactional(readOnly = true)
    public Workout getWorkoutById(UUID workoutId) {
        return workoutRepository
                .findWithExercisesByIdAndDeletedAtIsNull(workoutId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.WORKOUT_NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public List<Workout> getWorkoutsByIds(Collection<UUID> workoutIds) {
        return workoutRepository.findAllWithExercisesByIdIn(workoutIds);
    }

    @Transactional(readOnly = true)
    public List<UUID> getPersonalRecordIds(UUID userId, Collection<UUID> exerciseIds) {
        return workoutExerciseSetRepository.findPersonalRecordSetIds(userId, exerciseIds);
    }

    @Transactional
    public CreateWorkoutResponse createWorkout(UUID loginUserId, CreateWorkoutRequest request) {
        Workout created = workoutRepository
                .findByUserIdAndClientId(loginUserId, request.clientId())
                .orElse(null);
        if (created != null) {
            created.verifyNotDeleted();
            meterRegistry.counter("fitset.workout.create.duplicate").increment();
            return CreateWorkoutResponse.from(created);
        }

        verifyMyProfileExists(loginUserId);
        verifyLinkedRoutineExists(request.routineId());
        Set<UUID> exerciseIds = request.exerciseIds();
        Exercises exercises = requireExercises(exerciseIds);

        Workout workout = workoutRepository.save(request.toWorkout(loginUserId, exercises, clock.instant()));

        String title = titleOf(workout, exercises, exerciseIds);
        eventPublisher.publishEvent(new WorkoutRecordedEvent(workout, title, request.toShare()));
        eventPublisher.publishEvent(new WorkoutChangedEvent(loginUserId));

        return CreateWorkoutResponse.from(workout);
    }

    @Transactional
    public void updateWorkout(UUID loginUserId, UUID workoutId, UpdateWorkoutRequest request) {
        Workout workout = requireActiveWorkout(workoutId);
        Workout.Editor editor = workout.editBy(loginUserId);
        verifyLinkedRoutineExists(request.routineId());
        Set<UUID> exerciseIds = request.exerciseIds();
        Exercises exercises = requireExercises(exerciseIds);

        request.applyTo(editor, exercises, clock.instant());

        String title = titleOf(workout, exercises, exerciseIds);
        eventPublisher.publishEvent(new WorkoutUpdatedEvent(workoutId, title));
        eventPublisher.publishEvent(new WorkoutChangedEvent(loginUserId));
    }

    @Transactional
    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = requireActiveWorkout(workoutId);
        workout.deleteBy(loginUserId, clock.instant());
        eventPublisher.publishEvent(new WorkoutDeletedEvent(workoutId));
        eventPublisher.publishEvent(new WorkoutChangedEvent(loginUserId));
    }

    @Transactional
    public void deleteAllOf(UUID userId) {
        workoutRepository.deleteAllByUserId(userId);
        routineRepository.deleteAllByUserId(userId);
        eventPublisher.publishEvent(new WorkoutChangedEvent(userId));
    }

    private void verifyLinkedRoutineExists(@Nullable UUID routineId) {
        if (routineId != null && !routineRepository.existsByIdAndDeletedAtIsNull(routineId)) {
            throw new FitsetClientErrorException(ClientErrorCode.ROUTINE_NOT_FOUND);
        }
    }

    private String titleOf(Workout workout, Exercises exercises, Set<UUID> exerciseIds) {
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);
        var analysis = new WorkoutMuscleAnalysis(workout, exercises.muscles(), muscles);
        return WorkoutTitle.of(workout.getStartedAt(), analysis.primaryMuscles());
    }

    private Workout requireActiveWorkout(UUID id) {
        return workoutRepository
                .findActiveForUpdate(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.WORKOUT_NOT_FOUND));
    }

    private void verifyMyProfileExists(UUID loginUserId) {
        if (userProfileRepository.lockForWorkout(loginUserId).isEmpty()) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND);
        }
    }

    private Exercises requireExercises(Set<UUID> ids) {
        Exercises exercises = new Exercises(exerciseRepository.findAllByIdIn(ids));
        exercises.verifyContainsAll(ids);
        return exercises;
    }
}
