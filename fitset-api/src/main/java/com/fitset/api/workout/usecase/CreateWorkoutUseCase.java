package com.fitset.api.workout.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.exercise.service.ExerciseService;
import com.fitset.api.routine.service.RoutineService;
import com.fitset.api.user.service.UserProfileService;
import com.fitset.api.workout.usecase.input.ExerciseInput;
import com.fitset.api.workout.usecase.input.FeedInput;
import com.fitset.api.workout.usecase.input.HeartRateInput;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutHeartRate;
import com.fitset.core.domain.workout.repository.WorkoutHeartRateRepository;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class CreateWorkoutUseCase {

    private final WorkoutRepository workoutRepository;
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final FeedRepository feedRepository;
    private final UserProfileService userProfileService;
    private final RoutineService routineService;
    private final ExerciseService exerciseService;

    public record Input(
            UUID loginUserId,
            UUID clientId,
            UUID routineId,
            Instant startedAt,
            Instant endedAt,
            int activeDuration,
            List<ExerciseInput> exercises,
            HeartRateInput heartRate,
            FeedInput feed
    ) {

        Set<UUID> exerciseIds() {
            return exercises.stream().map(ExerciseInput::exerciseId).collect(toUnmodifiableSet());
        }

        public Workout toWorkout() {
            Workout workout = new Workout(loginUserId, clientId, routineId, startedAt, endedAt, activeDuration);
            exercises.forEach(exercise -> exercise.addTo(workout));

            return workout;
        }

        public Optional<WorkoutHeartRate> toHeartRate(Workout workout) {
            return Optional.ofNullable(heartRate).map(summary -> summary.toHeartRate(workout));
        }

        public Feed toFeed(Workout workout) {
            return new Feed(workout, feed.content(), feed.visibility(), Boolean.TRUE.equals(feed.hideWeight()),
                    !Boolean.FALSE.equals(feed.hideHeartRate()));
        }
    }

    public record Output(
            UUID workoutId
    ) {
    }

    public Output execute(Input input) {
        Optional<Workout> created = workoutRepository.findByUserIdAndClientId(input.loginUserId(), input.clientId());
        if (created.isPresent()) {
            created.get().verifyNotDeleted();
            return new Output(created.get().getId());
        }
        userProfileService.verifyProfileExists(input.loginUserId());
        routineService.verifyRoutineExists(input.routineId());
        exerciseService.verifyExercisesExist(input.exerciseIds());

        Workout workout = workoutRepository.save(input.toWorkout());
        input.toHeartRate(workout).ifPresent(workoutHeartRateRepository::save);
        feedRepository.save(input.toFeed(workout));

        return new Output(workout.getId());
    }
}
