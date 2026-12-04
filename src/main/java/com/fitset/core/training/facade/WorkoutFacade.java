package com.fitset.core.training.facade;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.dto.CreateWorkoutRequest;
import com.fitset.core.training.dto.CreateWorkoutResponse;
import com.fitset.core.training.dto.UpdateWorkoutRequest;
import com.fitset.core.training.dto.WorkoutListResponse;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class WorkoutFacade {

    private final WorkoutService workoutService;
    private final ExerciseService exerciseService;
    private final ProfileService profileService;

    @Transactional(readOnly = true)
    public WorkoutListResponse getWorkouts(
            UUID loginUserId,
            @Nullable YearMonth yearMonth,
            @Nullable UUID routineId,
            @Nullable Instant updatedSince,
            PageQuery pageQuery) {
        return workoutService.getWorkouts(loginUserId, yearMonth, routineId, updatedSince, pageQuery);
    }

    @Transactional
    public CreateWorkoutResponse createWorkout(UUID loginUserId, CreateWorkoutRequest request) {
        Workout created = workoutService.findByUserIdAndClientId(loginUserId, request.clientId());
        if (created != null) {
            created.verifyNotDeleted();
            return CreateWorkoutResponse.from(created);
        }

        profileService.verifyMyProfileExists(loginUserId);
        workoutService.verifyLinkedRoutineExists(request.routineId());
        List<Exercise> exercises = exerciseService.getRequiredExercisesByIds(request.exerciseIds());

        return workoutService.createWorkout(loginUserId, request, exercises);
    }

    @Transactional
    public void updateWorkout(UUID loginUserId, UUID workoutId, UpdateWorkoutRequest request) {
        workoutService.getOwnedWorkout(loginUserId, workoutId);
        workoutService.verifyLinkedRoutineExists(request.routineId());
        List<Exercise> exercises = exerciseService.getRequiredExercisesByIds(request.exerciseIds());

        workoutService.updateWorkout(loginUserId, workoutId, request, exercises);
    }

    @Transactional
    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        workoutService.deleteWorkout(loginUserId, workoutId);
    }
}
