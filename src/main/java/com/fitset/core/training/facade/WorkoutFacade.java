package com.fitset.core.training.facade;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.social.domain.SharedWorkout;
import com.fitset.core.social.dto.WorkoutDetailV2Response;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.dto.UpdateWorkoutRequest;
import com.fitset.core.training.dto.WorkoutListResponse;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.service.BodyWeightService;
import com.fitset.global.common.PageQuery;
import java.math.BigDecimal;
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
    private final BodyWeightService bodyWeightService;
    private final FeedService feedService;

    @Transactional(readOnly = true)
    public WorkoutListResponse getWorkouts(
            UUID loginUserId,
            @Nullable YearMonth yearMonth,
            @Nullable UUID routineId,
            @Nullable Instant updatedSince,
            PageQuery pageQuery) {
        return workoutService.getWorkouts(loginUserId, yearMonth, routineId, updatedSince, pageQuery);
    }

    public WorkoutDetailV2Response getWorkoutV2(UUID loginUserId, UUID workoutId) {
        return WorkoutDetail.load(
                        workoutService, exerciseService, bodyWeightService, feedService, loginUserId, workoutId)
                .response();
    }

    public record WorkoutDetail(SharedWorkout shared, WorkoutDetailV2Response response) {

        public static WorkoutDetail load(
                WorkoutService workoutService,
                ExerciseService exerciseService,
                BodyWeightService bodyWeightService,
                FeedService feedService,
                UUID loginUserId,
                UUID workoutId) {
            Workout workout = workoutService.getWorkoutById(workoutId);
            SharedWorkout sharedWorkout = feedService.getSharedWorkout(workout, loginUserId);
            List<Exercise> exercises = exerciseService.getExercisesByIds(workout.exerciseIds());
            List<UUID> personalRecordIds =
                    workoutService.getPersonalRecordIds(workout.getUserId(), workout.exerciseIds());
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

    @Transactional
    public void updateWorkout(UUID loginUserId, UUID workoutId, UpdateWorkoutRequest request) {
        workoutService.updateWorkout(loginUserId, workoutId, request);
    }

    @Transactional
    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        workoutService.deleteWorkout(loginUserId, workoutId);
    }
}
