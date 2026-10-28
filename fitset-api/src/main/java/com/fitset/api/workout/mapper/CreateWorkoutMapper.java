package com.fitset.api.workout.mapper;

import com.fitset.api.workout.CreateWorkoutUseCase.Input;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.workout.HeartRateBar;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutExercise;
import com.fitset.core.domain.workout.WorkoutHeartRate;
import java.util.List;
import java.util.Optional;

public final class CreateWorkoutMapper {

    private CreateWorkoutMapper() {
    }

    public static Workout toWorkout(Input input) {
        Workout workout = new Workout(input.loginUserId(), input.clientId(), input.routineId(),
                input.startedAt(), input.endedAt(), input.activeDuration());
        for (Input.Exercise exercise : input.exercises()) {
            WorkoutExercise added = workout.addExercise(exercise.exerciseId());
            exercise.sets().forEach(set -> added.addSet(
                    set.weight(), set.reps(), set.duration(), set.rest() == null ? 0 : set.rest()));
        }

        return workout;
    }

    public static Optional<WorkoutHeartRate> toHeartRate(Input input, Workout workout) {
        return Optional.ofNullable(input.heartRate())
                .map(heartRate -> new WorkoutHeartRate(workout, heartRate.averageBpm(), heartRate.maxBpm(),
                        toBars(heartRate.bars()), heartRate.zoneSeconds()));
    }

    public static Feed toFeed(Input input, Workout workout) {
        return new Feed(workout, input.feed().content(), input.feed().visibility(),
                Boolean.TRUE.equals(input.feed().hideWeight()), !Boolean.FALSE.equals(input.feed().hideHeartRate()));
    }

    private static List<HeartRateBar> toBars(List<Input.HeartRate.Bar> bars) {
        return bars.stream()
                .map(bar -> bar == null ? null : new HeartRateBar(bar.min(), bar.max()))
                .toList();
    }
}
