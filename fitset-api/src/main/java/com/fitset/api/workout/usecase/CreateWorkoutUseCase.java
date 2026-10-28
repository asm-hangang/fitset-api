package com.fitset.api.workout.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.workout.usecase.mapper.CreateWorkoutMapper;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.routine.repository.RoutineRepository;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedVisibility;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import com.fitset.core.domain.workout.HeartRateBar;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.repository.WorkoutHeartRateRepository;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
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
    private final UserProfileRepository userProfileRepository;
    private final RoutineRepository routineRepository;
    private final ExerciseRepository exerciseRepository;

    public record Input(
            UUID loginUserId,
            UUID clientId,
            UUID routineId,
            Instant startedAt,
            Instant endedAt,
            int activeDuration,
            List<Exercise> exercises,
            HeartRate heartRate,
            Feed feed
    ) {

        public record Exercise(
                @NotNull UUID exerciseId,
                @NotEmpty @Valid List<Set> sets
        ) {

            public record Set(
                    BigDecimal weight,
                    Integer reps,
                    Integer duration,
                    Integer rest
            ) {
            }
        }

        public record HeartRate(
                @NotNull Integer averageBpm,
                @NotNull Integer maxBpm,
                @NotNull List<HeartRateBar> bars,
                @NotNull List<@NotNull Integer> zoneSeconds
        ) {
        }

        public record Feed(
                String content,
                @NotNull FeedVisibility visibility,
                Boolean hideWeight,
                Boolean hideHeartRate
        ) {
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
        userProfileRepository.verifyMyProfileExists(input.loginUserId());
        Optional.ofNullable(input.routineId()).ifPresent(routineRepository::verifyExistsByIdAndDeletedAtIsNull);
        Set<UUID> exerciseIds = input.exercises().stream().map(Input.Exercise::exerciseId).collect(toUnmodifiableSet());
        exerciseRepository.verifyAllExistByIdIn(exerciseIds);
        Workout newWorkout = CreateWorkoutMapper.toWorkout(input);
        Workout workout = workoutRepository.save(newWorkout);

        CreateWorkoutMapper.toHeartRate(input, workout).ifPresent(workoutHeartRateRepository::save);
        Feed feed = CreateWorkoutMapper.toFeed(input, workout);
        feedRepository.save(feed);

        return new Output(workout.getId());
    }
}
