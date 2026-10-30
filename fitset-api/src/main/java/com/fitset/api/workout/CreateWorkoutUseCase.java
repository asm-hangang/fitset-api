package com.fitset.api.workout;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.workout.mapper.CreateWorkoutMapper;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.routine.RoutineRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutHeartRateRepository;
import com.fitset.core.domain.workout.WorkoutRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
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
            @Nullable UUID routineId,
            Instant startedAt,
            Instant endedAt,
            int activeDuration,
            List<Exercise> exercises,
            @Nullable HeartRate heartRate,
            Feed feed
    ) {

        public record Exercise(
                @NotNull UUID exerciseId,
                @NotEmpty @Valid List<@NotNull Set> sets
        ) {

            public record Set(
                    @Nullable BigDecimal weight,
                    @Nullable Integer reps,
                    @Nullable Integer duration,
                    @Nullable Integer rest
            ) {
            }
        }

        public record HeartRate(
                @NotNull Integer averageBpm,
                @NotNull Integer maxBpm,
                @NotNull @Valid List<Bar> bars,
                @NotNull List<@NotNull Integer> zoneSeconds
        ) {

            public record Bar(
                    @NotNull Integer min,
                    @NotNull Integer max
            ) {
            }
        }

        public record Feed(
                @Nullable String content,
                @NotNull FeedVisibility visibility,
                @Nullable Boolean hideWeight,
                @Nullable Boolean hideHeartRate
        ) {
        }
    }

    public record Output(
            UUID workoutId
    ) {
    }

    @Transactional
    public Output execute(Input input) {
        return workoutRepository.findByUserIdAndClientId(input.loginUserId(), input.clientId())
                .map(this::toOutputOfCreated)
                .orElseGet(() -> create(input));
    }

    private Output toOutputOfCreated(Workout created) {
        created.verifyNotDeleted();
        return new Output(created.getId());
    }

    private Output create(Input input) {
        userProfileRepository.verifyMyProfileExists(input.loginUserId());
        verifyLinkedRoutineExists(input.routineId());
        Set<UUID> exerciseIds = exerciseIdsOf(input.exercises());
        List<Exercise> exercises = exerciseRepository.getAllByIdIn(exerciseIds);

        Workout newWorkout = CreateWorkoutMapper.toWorkout(input, exercises);
        Workout workout = workoutRepository.save(newWorkout);

        CreateWorkoutMapper.toHeartRate(input, workout).ifPresent(workoutHeartRateRepository::save);
        Feed feed = CreateWorkoutMapper.toFeed(input, workout);
        feedRepository.save(feed);

        return new Output(workout.getId());
    }

    private void verifyLinkedRoutineExists(@Nullable UUID routineId) {
        if (routineId != null) {
            routineRepository.verifyExistsByIdAndDeletedAtIsNull(routineId);
        }
    }

    private Set<UUID> exerciseIdsOf(List<Input.Exercise> exercises) {
        return exercises.stream().map(Input.Exercise::exerciseId).collect(toUnmodifiableSet());
    }
}
