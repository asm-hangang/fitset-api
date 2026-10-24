package com.fitset.workout.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.exercise.service.ExerciseService;
import com.fitset.routine.service.RoutineService;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.social.repository.FeedRepository;
import com.fitset.user.service.UserProfileService;
import com.fitset.workout.domain.HeartRateBar;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutHeartRate;
import com.fitset.workout.repository.WorkoutHeartRateRepository;
import com.fitset.workout.repository.WorkoutRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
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

    public record ExerciseInput(
            @NotNull UUID exerciseId,
            @NotEmpty @Valid List<SetInput> sets
    ) {

        private void addTo(Workout workout) {
            WorkoutExercise added = workout.addExercise(exerciseId);
            sets.forEach(set -> set.addTo(added));
        }
    }

    public record SetInput(
            BigDecimal weight,
            Integer reps,
            Integer duration,
            Integer rest
    ) {

        private void addTo(WorkoutExercise exercise) {
            exercise.addSet(weight, reps, duration, rest == null ? 0 : rest);
        }
    }

    public record HeartRateInput(
            @NotNull Integer averageBpm,
            @NotNull Integer maxBpm,
            @NotNull List<@Valid HeartRateBar> bars,
            @NotNull List<@NotNull Integer> zoneSeconds
    ) {

        private WorkoutHeartRate toHeartRate(Workout workout) {
            return new WorkoutHeartRate(workout, averageBpm, maxBpm, bars, zoneSeconds);
        }
    }

    public record FeedInput(
            @Size(max = 500) String content,
            @NotNull FeedVisibility visibility,
            Boolean hideWeight,
            Boolean hideHeartRate
    ) {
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
