package com.fitset.api.workout.mapper;

import static java.util.Objects.requireNonNull;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.workout.CreateWorkoutUseCase.Input;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedSharing;
import com.fitset.core.domain.workout.HeartRateBar;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutExercise;
import com.fitset.core.domain.workout.WorkoutHeartRate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class CreateWorkoutMapper {

    private CreateWorkoutMapper() {
    }

    public static Workout toWorkout(Input input, List<Exercise> exercises) {
        Workout workout = new Workout(input.loginUserId(), input.clientId(), input.routineId(),
                input.startedAt(), input.endedAt(), input.activeDuration());
        Map<UUID, ExerciseType> exerciseTypeById = exercises.stream()
                .collect(toMap(Exercise::getId, Exercise::getExerciseType));
        for (Input.Exercise exercise : input.exercises()) {
            ExerciseType exerciseType = requireNonNull(exerciseTypeById.get(exercise.exerciseId()));
            WorkoutExercise added = workout.addExercise(exercise.exerciseId());
            exercise.sets().forEach(set -> added.addSet(
                    exerciseType, set.weight(), set.reps(), set.duration(), set.rest() == null ? 0 : set.rest()));
        }

        return workout;
    }

    public static Optional<WorkoutHeartRate> toHeartRate(Input input, Workout workout) {
        return Optional.ofNullable(input.heartRate())
                .map(heartRate -> new WorkoutHeartRate(workout, heartRate.averageBpm(), heartRate.maxBpm(),
                        toBars(heartRate.bars()), heartRate.zoneSeconds()));
    }

    public static Feed toFeed(Input input, Workout workout) {
        FeedSharing sharing = new FeedSharing(
                input.feed().visibility(), input.feed().hideWeight(), input.feed().hideHeartRate());

        return new Feed(workout, input.feed().content(), sharing);
    }

    private static List<HeartRateBar> toBars(List<Input.HeartRate.Bar> bars) {
        return bars.stream()
                .map(bar -> bar == null ? null : new HeartRateBar(bar.min(), bar.max()))
                .toList();
    }
}
