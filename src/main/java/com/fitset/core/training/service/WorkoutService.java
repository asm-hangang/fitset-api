package com.fitset.core.training.service;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.training.domain.Routine;
import com.fitset.core.training.domain.Workout;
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
import com.fitset.core.training.repository.WorkoutQueryDslRepository;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Instant;
import java.time.YearMonth;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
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

        List<UUID> linkedRoutineIds = workouts.getContent().stream()
                .map(Workout::getRoutineId)
                .filter(Objects::nonNull)
                .toList();
        List<Routine> routines = routineRepository.findAllByIdIn(linkedRoutineIds);

        return WorkoutListResponse.of(workouts, routines);
    }

    @Transactional(readOnly = true)
    public Workout getWorkoutById(UUID workoutId) {
        Workout workout = requireActiveWorkout(workoutId);
        workout.setCount();
        workout.heartRate();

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
        return workoutExerciseSetRepository.findPersonalRecordSetIds(userId, exerciseIds);
    }

    @Transactional
    public CreateWorkoutResponse createWorkout(UUID loginUserId, CreateWorkoutRequest request) {
        Workout created = workoutRepository
                .findByUserIdAndClientId(loginUserId, request.clientId())
                .orElse(null);
        if (created != null) {
            created.verifyNotDeleted();
            return CreateWorkoutResponse.from(created);
        }

        verifyMyProfileExists(loginUserId);
        verifyLinkedRoutineExists(request.routineId());
        List<Exercise> exercises = requireExercises(request.exerciseIds());

        Workout workout = workoutRepository.save(request.toWorkout(loginUserId, exercises));

        String title = workout.title(ExerciseMuscles.from(exercises), readMuscles(request.exerciseIds()));
        eventPublisher.publishEvent(new WorkoutRecordedEvent(workout, title, request.toShare()));
        eventPublisher.publishEvent(new WorkoutChangedEvent(loginUserId));

        return CreateWorkoutResponse.from(workout);
    }

    @Transactional
    public void updateWorkout(UUID loginUserId, UUID workoutId, UpdateWorkoutRequest request) {
        Workout workout = requireActiveWorkout(workoutId);
        workout.verifyOwner(loginUserId);
        verifyLinkedRoutineExists(request.routineId());
        List<Exercise> exercises = requireExercises(request.exerciseIds());

        request.applyTo(workout, exercises);

        String title = workout.title(ExerciseMuscles.from(exercises), readMuscles(request.exerciseIds()));
        eventPublisher.publishEvent(new WorkoutUpdatedEvent(workoutId, title));
        eventPublisher.publishEvent(new WorkoutChangedEvent(loginUserId));
    }

    @Transactional
    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = requireActiveWorkout(workoutId);
        workout.verifyOwner(loginUserId);

        workout.delete();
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

    private List<MuscleCategory> readMuscles(Collection<UUID> exerciseIds) {
        return muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);
    }

    private Workout requireActiveWorkout(UUID id) {
        return workoutRepository
                .findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.WORKOUT_NOT_FOUND));
    }

    private void verifyMyProfileExists(UUID loginUserId) {
        if (!userProfileRepository.existsByUserId(loginUserId)) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND);
        }
    }

    private List<Exercise> requireExercises(Set<UUID> ids) {
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(ids);
        if (exercises.size() != ids.size()) {
            throw new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND);
        }

        return exercises;
    }
}
