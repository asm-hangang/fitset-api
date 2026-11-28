package com.fitset.domain.social.feed;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.MuscleCategory;
import com.fitset.domain.exercise.MuscleCategoryRepository;
import com.fitset.domain.training.workout.Workout;
import com.fitset.domain.training.workout.WorkoutRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedSummaryReader {

    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;

    public FeedSummary read(Feed feed) {
        return readAll(List.of(feed)).getFirst();
    }

    public List<FeedSummary> readAll(List<Feed> feeds) {
        List<UUID> workoutIds = feeds.stream().map(Feed::getWorkoutId).toList();
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIds);
        Set<UUID> exerciseIds = workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        return FeedSummary.listOf(feeds, workouts, exerciseMuscles, muscles);
    }
}
