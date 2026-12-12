package com.fitset.core.social.service;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.social.domain.SharedWorkout;
import com.fitset.core.social.dto.WorkoutDetailV2Response;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.service.BodyWeightService;
import java.math.BigDecimal;
import java.util.List;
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
        return load(loginUserId, workoutId).response();
    }

    public record WorkoutDetail(SharedWorkout shared, WorkoutDetailV2Response response) {}

    public WorkoutDetail load(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutService.getWorkoutById(workoutId);
        SharedWorkout sharedWorkout = feedService.getSharedWorkout(workout, loginUserId);
        List<Exercise> exercises = exerciseService.getExercisesByIds(workout.exerciseIds());
        List<UUID> personalRecordIds = workoutService.getPersonalRecordIds(workout.getUserId(), workout.exerciseIds());
        BigDecimal bodyWeight = bodyWeightService.findWeightAt(workout.getUserId(), workout.getStartedAt());

        return new WorkoutDetail(
                sharedWorkout,
                WorkoutDetailV2Response.of(
                        workout,
                        exercises,
                        personalRecordIds,
                        bodyWeight,
                        sharedWorkout.heartRateVisibleTo(loginUserId),
                        sharedWorkout.feedId(),
                        sharedWorkout.isWeightHiddenFrom(loginUserId),
                        loginUserId));
    }
}
