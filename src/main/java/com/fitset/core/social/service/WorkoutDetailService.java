package com.fitset.core.social.service;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.social.domain.SharedWorkout;
import com.fitset.core.social.dto.SharedWorkoutDetailResponse;
import com.fitset.core.social.dto.WorkoutDetailV2Response;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.service.BodyWeightService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class WorkoutDetailService {

    private final WorkoutService workoutService;
    private final ExerciseService exerciseService;
    private final BodyWeightService bodyWeightService;
    private final FeedService feedService;

    public WorkoutDetailV2Response getWorkoutV2(UUID loginUserId, UUID workoutId) {
        return loadDetail(loginUserId, workoutId, false).response();
    }

    public SharedWorkoutDetailResponse getSharedWorkoutDetail(UUID loginUserId, UUID workoutId) {
        return loadDetail(loginUserId, workoutId, true);
    }

    private SharedWorkoutDetailResponse loadDetail(UUID loginUserId, UUID workoutId, boolean includeFeedMuscles) {
        Workout workout = workoutService.getWorkoutById(workoutId);
        SharedWorkout sharedWorkout = feedService.getSharedWorkout(workout, loginUserId);
        Set<UUID> exerciseIds = workout.exerciseIds();
        boolean withMuscles = includeFeedMuscles && sharedWorkout.feed() != null;
        List<Exercise> exercises = withMuscles
                ? exerciseService.getExercisesWithMusclesByIds(exerciseIds)
                : exerciseService.getExercisesByIds(exerciseIds);
        List<UUID> personalRecordIds = workoutService.getPersonalRecordIds(workout.getUserId(), exerciseIds);
        BigDecimal bodyWeight = bodyWeightService.findWeightAt(workout.getUserId(), workout.getStartedAt());

        return new SharedWorkoutDetailResponse(
                sharedWorkout,
                WorkoutDetailV2Response.of(sharedWorkout, exercises, personalRecordIds, bodyWeight, loginUserId),
                withMuscles ? ExerciseMuscles.from(exercises) : new ExerciseMuscles(List.of()));
    }
}
